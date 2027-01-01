package dev.universalcraft.core;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TryCatchBlockNode;
import org.objectweb.asm.tree.TypeInsnNode;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Empty classes for the game and loader classes a forced mod names but no longer exists, so that the mod's own classes
 * still link and only the code that really reaches a missing class fails. They are stored as resources under
 * {@link #FOLDER}: the UniversalCraft class loader defines one only when nothing else has a class of that name.
 */
final class StandIns {
    static final String FOLDER = "META-INF/universalcraft/standins/";

    private StandIns() { }

    /** What is known about one missing class from the way the mod uses it. */
    static final class Use {
        boolean itf, concrete, thrown, annotationOnly = true, event;
        /** Descriptors of the constructors called on it. */
        final Set<String> constructors = new TreeSet<>();
    }

    private static boolean gameOrLoader(String name) {
        return name.startsWith("net/minecraft/") || name.startsWith("com/mojang/")
                || name.startsWith("net/minecraftforge/") || name.startsWith("net/neoforged/");
    }

    /**
     * Classes that every side had and only the client has now. Code both sides run still names them, so on a server
     * they need to exist, if empty.
     */
    static void moved(Map<String, byte[]> files) {
        String moved = "net/minecraft/client/renderer/block/BlockAndTintGetter";
        for (Map.Entry<String, byte[]> e : files.entrySet()) {
            if (!e.getKey().endsWith(".class") || !new String(e.getValue(), java.nio.charset.StandardCharsets.ISO_8859_1).contains(moved)) continue;
            org.objectweb.asm.ClassWriter out = new org.objectweb.asm.ClassWriter(0);
            out.visit(org.objectweb.asm.Opcodes.V17, org.objectweb.asm.Opcodes.ACC_PUBLIC | org.objectweb.asm.Opcodes.ACC_ABSTRACT
                    | org.objectweb.asm.Opcodes.ACC_INTERFACE, moved, null, "java/lang/Object",
                    new String[] {"net/minecraft/world/level/BlockAndLightGetter"});
            out.visitEnd();
            files.put(FOLDER + moved + ".class", out.toByteArray());
            return;
        }
    }

    /** Adds the stand-ins to the jar; {@code now} is what the mod can link against, {@code before} the game it was built for. */
    static void apply(Map<String, byte[]> files, Universe now, Universe before) throws IOException {
        if (now == null) return;
        Map<String, Use> uses = new TreeMap<>();
        collect(files, now, uses);
        uses.values().removeIf(u -> u.annotationOnly);
        if (uses.isEmpty()) return;
        Map<String, byte[]> made = new LinkedHashMap<>();
        List<String> queue = new ArrayList<>(uses.keySet());
        for (int i = 0; i < queue.size(); i++) {
            String name = queue.get(i);
            Use use = uses.getOrDefault(name, new Use());
            ClassInfo old = before == null ? null : before.get(name);
            // The classes a stand-in extends may be gone too.
            if (old != null) {
                List<String> parents = new ArrayList<>(old.interfaces);
                if (old.superName != null) parents.add(old.superName);
                for (String p : parents) {
                    if (gameOrLoader(p) && now.get(p) == null && !queue.contains(p)) {
                        queue.add(p);
                        Use parent = new Use();
                        parent.itf = !p.equals(old.superName);
                        uses.put(p, parent);
                    }
                }
            }
            made.put(FOLDER + name + ".class", make(name, use, old));
        }
        files.putAll(made);
    }

    private static byte[] make(String name, Use use, ClassInfo old) {
        boolean itf = old != null ? old.isInterface() : use.itf && !use.concrete;
        String parent = "java/lang/Object";
        List<String> interfaces = new ArrayList<>();
        if (old != null) {
            if (!itf && old.superName != null) parent = old.superName;
            interfaces.addAll(old.interfaces);
        } else if (!itf && (use.thrown || name.endsWith("Exception"))) {
            parent = "java/lang/RuntimeException";
        } else if (!itf && (name.startsWith("net/minecraftforge/") || name.startsWith("net/neoforged/")) && (use.event || name.contains("Event"))) {
            boolean neo = name.startsWith("net/neoforged/");
            parent = neo ? "net/neoforged/bus/api/Event" : "net/minecraftforge/eventbus/api/Event";
            // Without source metadata the bus is unknown. The Neo event bus accepts this marker on either bus;
            // known source classes take the earlier branch and preserve their actual IModBusEvent membership.
            if (neo) interfaces.add("dev/universalcraft/neo/UnknownBusEvent");
        }
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V17, itf ? Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT : Opcodes.ACC_PUBLIC | Opcodes.ACC_SUPER,
                name, null, parent, interfaces.toArray(String[]::new));
        if (!itf) {
            Set<String> constructors = new TreeSet<>(use.constructors);
            constructors.add("()V");
            // Only a superclass with a no-argument constructor can be chained to; others fail when reached.
            for (String desc : constructors) {
                var m = w.visitMethod(Opcodes.ACC_PUBLIC, "<init>", desc, null, null);
                m.visitCode();
                m.visitVarInsn(Opcodes.ALOAD, 0);
                m.visitMethodInsn(Opcodes.INVOKESPECIAL, parent, "<init>", "()V", false);
                m.visitInsn(Opcodes.RETURN);
                m.visitMaxs(0, 0);
                m.visitEnd();
            }
        }
        w.visitEnd();
        return w.toByteArray();
    }

    private static void collect(Map<String, byte[]> files, Universe now, Map<String, Use> uses) throws IOException {
        for (var e : files.entrySet()) {
            if (e.getKey().endsWith(".jar") && e.getKey().startsWith("META-INF/")) {
                collect(Game.unzip(e.getValue()), now, uses);
                continue;
            }
            if (!Converter.isClass(e.getKey())) continue;
            ClassNode c = new ClassNode();
            new ClassReader(e.getValue()).accept(c, ClassReader.SKIP_FRAMES);
            names(c, now, uses);
            shapes(c, now, uses);
        }
    }

    /** Every class named other than as an annotation. */
    private static void names(ClassNode c, Universe now, Map<String, Use> uses) {
        ClassNode copy = new ClassNode();
        c.accept(copy);
        copy.visibleAnnotations = null;
        copy.invisibleAnnotations = null;
        copy.fields.forEach(f -> {
            f.visibleAnnotations = null;
            f.invisibleAnnotations = null;
        });
        copy.methods.forEach(m -> {
            m.visibleAnnotations = null;
            m.invisibleAnnotations = null;
            m.visibleParameterAnnotations = null;
            m.invisibleParameterAnnotations = null;
        });
        copy.accept(new ClassRemapper(new ClassNode(), new Remapper() {
            @Override
            public String map(String name) {
                if (gameOrLoader(name) && now.get(name) == null) uses.computeIfAbsent(name, k -> new Use()).annotationOnly = false;
                return name;
            }
        }));
    }

    private static void shapes(ClassNode c, Universe now, Map<String, Use> uses) {
        mark(uses, c.superName, u -> u.concrete = true);
        c.interfaces.forEach(i -> mark(uses, i, u -> u.itf = true));
        for (MethodNode m : c.methods) {
            if (subscribes(m)) {
                for (Type t : Type.getArgumentTypes(m.desc)) if (t.getSort() == Type.OBJECT) mark(uses, t.getInternalName(), u -> u.event = true);
            }
            for (TryCatchBlockNode t : m.tryCatchBlocks) mark(uses, t.type, u -> u.thrown = true);
            for (AbstractInsnNode i : m.instructions) {
                if (i instanceof MethodInsnNode call) {
                    if (call.getOpcode() == Opcodes.INVOKEINTERFACE || call.itf) mark(uses, call.owner, u -> u.itf = true);
                    else if (call.getOpcode() == Opcodes.INVOKEVIRTUAL) mark(uses, call.owner, u -> u.concrete = true);
                    if (call.name.equals("<init>")) mark(uses, call.owner, u -> u.constructors.add(call.desc));
                } else if (i instanceof TypeInsnNode type && type.getOpcode() == Opcodes.NEW) {
                    mark(uses, type.desc, u -> u.concrete = true);
                } else if (i instanceof InvokeDynamicInsnNode indy && indy.bsm.getOwner().equals("java/lang/invoke/LambdaMetafactory")) {
                    Type made = Type.getReturnType(indy.desc);
                    if (made.getSort() == Type.OBJECT) mark(uses, made.getInternalName(), u -> u.itf = true);
                    // A listener given as a lambda or a method reference names its event in the implemented signature.
                    if (indy.bsmArgs.length > 2 && indy.bsmArgs[2] instanceof Type t && t.getSort() == Type.METHOD) {
                        for (Type a : t.getArgumentTypes()) {
                            if (a.getSort() == Type.OBJECT && a.getInternalName().contains("Event")) mark(uses, a.getInternalName(), u -> u.event = true);
                        }
                    }
                }
            }
        }
    }

    private static boolean subscribes(MethodNode m) {
        if (m.visibleAnnotations == null) return false;
        for (AnnotationNode a : m.visibleAnnotations) if (a.desc.endsWith("/SubscribeEvent;")) return true;
        return false;
    }

    private static void mark(Map<String, Use> uses, String name, java.util.function.Consumer<Use> what) {
        Use u = name == null ? null : uses.get(name);
        if (u != null) what.accept(u);
    }
}
