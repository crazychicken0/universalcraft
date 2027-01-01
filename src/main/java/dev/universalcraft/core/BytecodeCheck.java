package dev.universalcraft.core;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.BasicValue;
import org.objectweb.asm.tree.analysis.Frame;
import org.objectweb.asm.tree.analysis.SimpleVerifier;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Checks, without a game, that the Java virtual machine would accept converted classes: the operand stack and local
 * types of every method (ASM's analysis with a verifier that knows the hierarchy of the game, the mod and our shims),
 * the stack map frames the class declares, and members declared twice. A class that fails here stops the game with a
 * VerifyError or ClassFormatError when it is loaded.
 *
 * <p>Like the JVM's verifier, any reference may be used as an interface. A class that cannot be found is assumed to
 * fit: missing classes are the {@link Verifier}'s to report.
 */
final class BytecodeCheck {
    /** SimpleVerifier's type for the null constant. */
    private static final Type NIL = Type.getObjectType("null");

    private final Universe now;

    BytecodeCheck(Universe now) {
        this.now = now;
    }

    /** One line for each method (or member) the game would refuse. */
    List<String> check(Iterable<byte[]> classes) {
        List<String> out = new ArrayList<>();
        for (byte[] bytes : classes) {
            ClassNode node = new ClassNode();
            new ClassReader(bytes).accept(node, ClassReader.EXPAND_FRAMES);
            check(node, out);
        }
        return out;
    }

    private void check(ClassNode node, List<String> out) {
        Set<String> seen = new HashSet<>();
        for (MethodNode m : node.methods) {
            if (!seen.add(m.name + m.desc)) out.add(node.name + " declares the method " + m.name + m.desc + " twice");
        }
        for (FieldNode f : node.fields) {
            if (!seen.add(f.name + ":" + f.desc)) out.add(node.name + " declares the field " + f.name + " twice");
        }
        Hierarchy verifier = new Hierarchy(node, mixinTarget(node));
        for (MethodNode m : node.methods) {
            if (m.instructions.size() == 0) continue;
            String where = node.name + "." + m.name + m.desc;
            String abstractNew = abstractNew(m);
            if (abstractNew != null) out.add(where + ": creates an instance of the abstract " + abstractNew);
            try {
                Frame<BasicValue>[] frames = new Analyzer<>(verifier).analyze(node.name, m);
                String problem = declared(node, m, frames, verifier);
                if (problem != null) out.add(where + ": " + problem);
            } catch (AnalyzerException e) {
                out.add(where + ": " + at(m, e.node) + e.getMessage().replaceFirst("^Error at instruction \\d+: ", ""));
            } catch (RuntimeException e) {
                out.add(where + ": could not be analyzed: " + e);
            }
        }
    }

    /** NEW of an abstract class or interface passes verification and then fails with InstantiationError. */
    private String abstractNew(MethodNode m) {
        for (AbstractInsnNode i : m.instructions) {
            if (!(i instanceof TypeInsnNode t) || t.getOpcode() != Opcodes.NEW) continue;
            ClassInfo c = now.get(t.desc);
            if (c != null && (c.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_INTERFACE)) != 0) return t.desc;
        }
        return null;
    }

    private static String at(MethodNode m, AbstractInsnNode i) {
        if (i == null) return "";
        int at = 0;
        for (AbstractInsnNode n : m.instructions) {
            if (n == i) break;
            if (n.getOpcode() >= 0) at++;
        }
        String what = i instanceof MethodInsnNode c ? " calling " + c.owner + "." + c.name + c.desc
                : i instanceof FieldInsnNode f ? " on field " + f.owner + "." + f.name
                : i instanceof TypeInsnNode t ? " on type " + t.desc : " opcode " + i.getOpcode();
        return "instruction " + at + what + ": ";
    }

    /** The frames the class declares must hold whatever the code can arrive with. */
    private String declared(ClassNode node, MethodNode m, Frame<BasicValue>[] frames, Hierarchy verifier) {
        if ((node.version & 0xFFFF) < Opcodes.V1_7) return null;
        AbstractInsnNode[] insns = m.instructions.toArray();
        for (int k = 0; k < insns.length; k++) {
            if (!(insns[k] instanceof FrameNode f)) continue;
            int next = k;
            while (next < insns.length && insns[next].getOpcode() < 0) next++;
            if (next == insns.length || frames[next] == null) continue;
            Frame<BasicValue> has = frames[next];
            int slot = 0;
            for (Object o : f.local) {
                BasicValue value = slot < has.getLocals() ? has.getLocal(slot) : BasicValue.UNINITIALIZED_VALUE;
                if (!verifier.fits(value, o)) {
                    return "local " + slot + " before instruction " + next + " is " + value + " where the stack map says " + o;
                }
                slot += o == Opcodes.LONG || o == Opcodes.DOUBLE ? 2 : 1;
            }
            if (f.stack.size() != has.getStackSize()) {
                return "the stack holds " + has.getStackSize() + " values where the stack map says " + f.stack.size() + " (before instruction " + next + ")";
            }
            for (int s = 0; s < f.stack.size(); s++) {
                if (!verifier.fits(has.getStack(s), f.stack.get(s))) {
                    return "stack value " + s + " before instruction " + next + " is " + has.getStack(s) + " where the stack map says " + f.stack.get(s);
                }
            }
        }
        return null;
    }

    /** ASM's type-checking interpreter over {@link Universe} instead of loaded classes. */
    private final class Hierarchy extends SimpleVerifier {
        private final String mixinTarget;
        private final String mixinOwner;

        Hierarchy(ClassNode c, String mixinTarget) {
            super(Opcodes.ASM9, Type.getObjectType(c.name), c.superName == null ? null : Type.getObjectType(c.superName),
                    c.interfaces.stream().map(Type::getObjectType).toList(), (c.access & Opcodes.ACC_INTERFACE) != 0);
            this.mixinTarget = mixinTarget;
            this.mixinOwner = c.name;
        }

        boolean fits(BasicValue value, Object declared) {
            if (declared == Opcodes.TOP || declared == Opcodes.UNINITIALIZED_THIS || declared instanceof org.objectweb.asm.tree.LabelNode) return true;
            if (declared == Opcodes.INTEGER) return value == BasicValue.INT_VALUE || BasicValue.INT_VALUE.equals(value);
            if (declared == Opcodes.FLOAT) return BasicValue.FLOAT_VALUE.equals(value);
            if (declared == Opcodes.LONG) return BasicValue.LONG_VALUE.equals(value);
            if (declared == Opcodes.DOUBLE) return BasicValue.DOUBLE_VALUE.equals(value);
            if (declared == Opcodes.NULL) return NIL.equals(value.getType());
            return isSubTypeOf(value, new BasicValue(Type.getObjectType((String) declared)));
        }

        @Override
        protected boolean isSubTypeOf(BasicValue value, BasicValue expected) {
            Type t = expected.getType(), u = value.getType();
            if (t == null) return u == null;
            if (t.getSort() != Type.OBJECT && t.getSort() != Type.ARRAY) return t.equals(u);
            if (mixinTarget != null && u != null && u.getSort() == Type.OBJECT && u.getInternalName().equals(mixinOwner)
                    && assignable(t, Type.getObjectType(mixinTarget))) return true;
            return reference(u) && assignable(t, u);
        }

        @Override
        public BasicValue merge(BasicValue v, BasicValue w) {
            if (v.equals(w)) return v;
            Type a = v.getType(), b = w.getType();
            if (!reference(a) || !reference(b)) return BasicValue.UNINITIALIZED_VALUE;
            if (a.equals(NIL)) return w;
            if (b.equals(NIL)) return v;
            Type common = common(a, b);
            return common.equals(a) ? v : common.equals(b) ? w : new BasicValue(common);
        }
    }

    private static boolean reference(Type t) {
        return t != null && (t.getSort() == Type.OBJECT || t.getSort() == Type.ARRAY);
    }

    private static final Type OBJECT = Type.getObjectType("java/lang/Object");

    private boolean assignable(Type t, Type u) {
        if (u.equals(NIL) || t.equals(u) || t.equals(OBJECT)) return true;
        if (t.getSort() == Type.ARRAY) {
            if (u.getSort() != Type.ARRAY) return false;
            Type te = component(t), ue = component(u);
            return reference(te) && reference(ue) && assignable(te, ue);
        }
        String name = t.getInternalName();
        ClassInfo target = now.get(name);
        if (u.getSort() == Type.ARRAY) return name.equals("java/lang/Cloneable") || name.equals("java/io/Serializable");
        if (target == null || target.isInterface()) return true;
        for (String c = u.getInternalName(); c != null; ) {
            if (c.equals(name)) return true;
            ClassInfo info = now.get(c);
            if (info == null) return true;
            c = info.superName;
        }
        return false;
    }

    private static String mixinTarget(ClassNode node) {
        List<AnnotationNode> annotations = new ArrayList<>();
        if (node.visibleAnnotations != null) annotations.addAll(node.visibleAnnotations);
        if (node.invisibleAnnotations != null) annotations.addAll(node.invisibleAnnotations);
        for (AnnotationNode annotation : annotations) {
            if (!annotation.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;") || annotation.values == null) continue;
            for (int i = 0; i + 1 < annotation.values.size(); i += 2) {
                if (annotation.values.get(i).equals("value") && annotation.values.get(i + 1) instanceof List<?> targets
                        && !targets.isEmpty() && targets.get(0) instanceof Type t && t.getSort() == Type.OBJECT) return t.getInternalName();
                if (annotation.values.get(i).equals("targets") && annotation.values.get(i + 1) instanceof List<?> targets
                        && !targets.isEmpty() && targets.get(0) instanceof String target) return target.replace('.', '/');
            }
        }
        return null;
    }

    private static Type component(Type array) {
        return Type.getType(array.getDescriptor().substring(1));
    }

    /** The nearest common superclass; "null", which fits anywhere, if a class needed to tell cannot be found. */
    private Type common(Type a, Type b) {
        if (a.getSort() == Type.ARRAY || b.getSort() == Type.ARRAY) {
            if (a.getSort() == Type.ARRAY && b.getSort() == Type.ARRAY) {
                Type x = component(a), y = component(b);
                if (reference(x) && reference(y)) {
                    Type c = common(x, y);
                    return c.equals(NIL) ? c : Type.getType("[" + c.getDescriptor());
                }
            }
            return OBJECT;
        }
        Set<String> above = new HashSet<>();
        boolean known = true;
        for (String c = a.getInternalName(); c != null && above.add(c); ) {
            ClassInfo info = now.get(c);
            if (info == null) {
                known = false;
                break;
            }
            c = info.isInterface() ? "java/lang/Object" : info.superName;
        }
        for (String c = b.getInternalName(); c != null; ) {
            if (above.contains(c) && !c.equals("java/lang/Object")) return Type.getObjectType(c);
            ClassInfo info = now.get(c);
            if (info == null) return NIL;
            c = info.isInterface() ? null : info.superName;
        }
        return known ? OBJECT : NIL;
    }

    /** {@code BytecodeCheck TARGET CACHE JAR...}: checks every class of the jars against the game and each other. */
    public static void main(String[] args) throws IOException {
        Game game = new Game(args[0], Path.of(args[1]));
        List<byte[]> classes = new ArrayList<>();
        Map<String, ClassInfo> own = new HashMap<>();
        for (int i = 2; i < args.length; i++) collect(Game.unzip(Files.readAllBytes(Path.of(args[i]))), classes, own);
        List<String> found = new BytecodeCheck(new Universe(List.of(own, ForgeLayerMixins.overlay(game.classes), game.classes))).check(classes);
        found.forEach(System.out::println);
        System.out.println(classes.size() + " classes, " + found.size() + " refused");
    }

    private static void collect(Map<String, byte[]> files, List<byte[]> classes, Map<String, ClassInfo> own) throws IOException {
        for (var e : files.entrySet()) {
            if (e.getKey().endsWith(".jar")) collect(Game.unzip(e.getValue()), classes, own);
            else if (Converter.isClass(e.getKey())) {
                classes.add(e.getValue());
                ClassInfo c = ClassInfo.read(e.getValue());
                own.put(c.name, c);
            }
        }
    }
}
