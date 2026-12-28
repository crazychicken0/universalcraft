package dev.universalcraft.core;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.MultiANewArrayInsnNode;
import org.objectweb.asm.tree.TryCatchBlockNode;
import org.objectweb.asm.tree.TypeInsnNode;

import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finds the code of Forge mods that only data generation runs. Forge posts {@code GatherDataEvent} only when a
 * developer generates the mod's JSON files, never in a game, so a method that takes one is never called in a game,
 * and neither is what only such methods reach.
 *
 * <p>Two reachability passes over the mods' own classes decide this. The game pass starts from everything a loader,
 * another mod or the game could find: classes with annotations someone scans for, mixins, services, class names in
 * resources, and every overridable method of a class that is ever instantiated. The data pass starts from the methods
 * that take the event. Code the data pass reaches and the game pass does not is data-generation only. Over-reaching in
 * the game pass only keeps code checked, so every doubtful case counts as reachable.
 *
 * <p>Classes only data generation uses are left as they are but not checked; their problems become warnings.
 * Methods only data generation calls, inside classes the game does use, get a body that throws, so that the JVM never
 * has to load data generation classes while verifying a class the game needs.
 */
final class DataGenOnly {
    static final Set<String> EVENTS = Set.of("net/minecraftforge/data/event/GatherDataEvent");

    /** Annotations nobody scans for at runtime; any other annotation may make a class reachable through reflection. */
    private static final Pattern INERT = Pattern.compile("L(?:java/lang/(?:Deprecated|FunctionalInterface|SafeVarargs|Override)|javax/annotation/|"
            + "org/jetbrains/annotations/|org/checkerframework/|edu/umd/|com/google/errorprone/|net/minecraft/|"
            + "net/fabricmc/api/Environment|net/minecraftforge/api/distmarker/|kotlin/Metadata|lombok/).*");
    private static final Pattern DOTTED = Pattern.compile("[A-Za-z_$][\\w$]*(?:[./][A-Za-z_$][\\w$]*)+");

    private final Map<String, ClassNode> classes = new HashMap<>();
    private final Set<String> entries = new HashSet<>();

    /** Classes only data generation uses. */
    final Set<String> classesOnly = new TreeSet<>();
    /** "owner.name(desc)" of methods, in classes the game uses, that only data generation calls. */
    final Set<String> methodsOnly = new TreeSet<>();

    /**
     * @param files   the mods' files, classes under their final names
     * @param mixins  classes listed in mixin configs
     */
    DataGenOnly(Collection<Map<String, byte[]>> files, Set<String> mixins) {
        for (Map<String, byte[]> f : files) {
            for (var e : f.entrySet()) {
                if (!Converter.isClass(e.getKey())) continue;
                ClassNode node = new ClassNode();
                new ClassReader(e.getValue()).accept(node, ClassReader.SKIP_FRAMES);
                classes.put(node.name, node);
            }
        }
        entries.addAll(mixins);
        for (Map<String, byte[]> f : files) {
            for (var e : f.entrySet()) {
                String name = e.getKey();
                if (Converter.isClass(name)) continue;
                if (name.startsWith("META-INF/services/")) entries.add(name.substring(18).replace('.', '/'));
                if (text(name)) names(new String(e.getValue(), StandardCharsets.UTF_8), entries);
            }
        }
        for (ClassNode c : classes.values()) if (scanned(c)) entries.add(c.name);
        entries.retainAll(classes.keySet());
        if (!hasRoots()) return;

        Pass game = new Pass(false);
        for (String c : entries) game.entry(c);
        game.run();
        Pass data = new Pass(true);
        for (ClassNode c : classes.values()) for (MethodNode m : c.methods) if (takesEvent(m)) data.reach(c.name, key(m));
        data.run();

        String why = System.getProperty("universalcraft.datagen.why");
        if (why != null) for (String c : why.split(",")) System.out.println("datagen-why " + c + ": " + game.chain("class:" + c.replace('.', '/')));

        Set<String> used = new HashSet<>(game.referenced);
        for (String c : new ArrayList<>(used)) addSupers(c, used);
        for (String c : data.referenced) if (classes.containsKey(c) && !used.contains(c)) classesOnly.add(c);
        for (String m : data.reached) {
            String owner = m.substring(0, m.indexOf('.'));
            if (!game.reached.contains(m) && !classesOnly.contains(owner)) methodsOnly.add(m);
        }
    }

    private boolean hasRoots() {
        for (ClassNode c : classes.values()) for (MethodNode m : c.methods) if (takesEvent(m)) return true;
        return false;
    }

    boolean isEmpty() {
        return classesOnly.isEmpty() && methodsOnly.isEmpty();
    }

    private static boolean text(String name) {
        return name.matches("(?i).*\\.(json|toml|txt|cfg|properties|mcmeta|json5|yml|yaml)") || !name.contains(".");
    }

    private void names(String text, Set<String> into) {
        Matcher m = DOTTED.matcher(text);
        while (m.find()) {
            String n = m.group().replace('.', '/');
            if (classes.containsKey(n)) into.add(n);
        }
    }

    /** A class that a loader, another mod or the game may find through its annotations. */
    private static boolean scanned(ClassNode c) {
        if (live(c.visibleAnnotations) || live(c.invisibleAnnotations)) return true;
        for (MethodNode m : c.methods) if (live(m.visibleAnnotations) || live(m.invisibleAnnotations)) return true;
        for (FieldNode f : c.fields) if (live(f.visibleAnnotations) || live(f.invisibleAnnotations)) return true;
        return false;
    }

    private static boolean live(List<AnnotationNode> list) {
        if (list == null) return false;
        for (AnnotationNode a : list) if (!INERT.matcher(a.desc).matches()) return true;
        return false;
    }

    static boolean takesEvent(MethodNode m) {
        for (Type t : Type.getArgumentTypes(m.desc)) if (t.getSort() == Type.OBJECT && EVENTS.contains(t.getInternalName())) return true;
        return false;
    }

    private static String key(MethodNode m) {
        return m.name + m.desc;
    }

    private void addSupers(String c, Set<String> into) {
        ClassNode node = classes.get(c);
        if (node == null) return;
        List<String> up = new ArrayList<>(node.interfaces);
        if (node.superName != null) up.add(node.superName);
        for (String s : up) if (into.add(s)) addSupers(s, into);
    }

    /** One reachability pass. */
    private final class Pass {
        final boolean data;
        final Set<String> reached = new HashSet<>();
        final Set<String> touched = new HashSet<>();
        final Set<String> instantiated = new HashSet<>();
        /** Mod classes that reached code names, and so may make the JVM load. */
        final Set<String> referenced = new HashSet<>();
        private final Deque<String> work = new ArrayDeque<>();
        /** For the universalcraft.datagen.why diagnostic: what first reached a method or class. */
        private final Map<String, String> from = new HashMap<>();
        private String current = "entry";

        Pass(boolean data) {
            this.data = data;
        }

        /** The chain of methods that first reached {@code what}, back to an entry point. */
        String chain(String what) {
            if (!from.containsKey(what)) return "not reached";
            StringBuilder s = new StringBuilder();
            Set<String> seen = new HashSet<>();
            for (String at = from.get(what); at != null && seen.add(at); at = from.get(at)) s.append(" <- ").append(at);
            return s.toString();
        }

        private void note(String what) {
            from.putIfAbsent(what, current);
        }

        void entry(String c) {
            String before = current;
            current = "entry " + c;
            note("class:" + c);
            instantiate(c);
            ClassNode node = classes.get(c);
            // Private methods only their class calls, unless something finds them by an annotation.
            for (MethodNode m : node.methods) {
                boolean visible = (m.access & Opcodes.ACC_PRIVATE) == 0 || live(m.visibleAnnotations) || live(m.invisibleAnnotations);
                if (visible && (data || !takesEvent(m))) reach(c, key(m));
            }
            current = before;
        }

        void run() {
            while (!work.isEmpty()) {
                String m = work.pop();
                current = m;
                int dot = m.indexOf('.');
                visit(classes.get(m.substring(0, dot)), m.substring(dot + 1));
            }
        }

        void reach(String owner, String key) {
            ClassNode c = declaring(owner, key);
            if (c == null) return;
            touch(c.name);
            if (reached.add(c.name + "." + key)) {
                note(c.name + "." + key);
                work.push(c.name + "." + key);
            }
        }

        /** The mod class that declares the method a call on {@code owner} resolves to, if any. */
        private ClassNode declaring(String owner, String key) {
            for (ClassNode c = classes.get(owner); c != null; c = c.superName == null ? null : classes.get(c.superName)) {
                for (MethodNode m : c.methods) if (key.equals(key(m))) return c;
            }
            // Default methods of the mod's interfaces.
            ClassNode start = classes.get(owner);
            if (start == null) return null;
            for (String i : start.interfaces) {
                ClassNode found = declaring(i, key);
                if (found != null) return found;
            }
            return start.superName == null ? null : declaringInterface(start.superName, key);
        }

        private ClassNode declaringInterface(String owner, String key) {
            ClassNode c = classes.get(owner);
            if (c == null) return null;
            for (String i : c.interfaces) {
                ClassNode found = declaring(i, key);
                if (found != null) return found;
            }
            return c.superName == null ? null : declaringInterface(c.superName, key);
        }

        void touch(String c) {
            ClassNode node = classes.get(c);
            if (node == null) return;
            referenced.add(c);
            note("class:" + c);
            if (!touched.add(c)) return;
            if (node.superName != null) touch(node.superName);
            for (MethodNode m : node.methods) if (m.name.equals("<clinit>")) reach(c, key(m));
        }

        void instantiate(String c) {
            ClassNode node = classes.get(c);
            if (node == null || !instantiated.add(c)) return;
            touch(c);
            // Anyone holding the object may call its overridable methods, the game included.
            for (MethodNode m : node.methods) {
                boolean open = (m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE)) == 0 && !m.name.startsWith("<");
                if (open && (data || !takesEvent(m))) reach(c, key(m));
            }
            if (node.superName != null) instantiate(node.superName);
            for (String i : node.interfaces) instantiate(i);
        }

        private void type(String internal) {
            if (internal == null) return;
            Type t = internal.startsWith("[") ? Type.getType(internal) : Type.getObjectType(internal);
            while (t.getSort() == Type.ARRAY) t = t.getElementType();
            if (t.getSort() == Type.OBJECT && classes.containsKey(t.getInternalName())) {
                referenced.add(t.getInternalName());
                note("class:" + t.getInternalName());
            }
        }

        private void descriptor(String desc) {
            Type t = Type.getType(desc);
            if (t.getSort() == Type.METHOD) {
                for (Type a : t.getArgumentTypes()) type(a.getDescriptor().startsWith("L") ? a.getInternalName() : a.getDescriptor());
                Type r = t.getReturnType();
                type(r.getSort() == Type.OBJECT ? r.getInternalName() : r.getDescriptor());
            } else if (t.getSort() == Type.OBJECT) type(t.getInternalName());
            else if (t.getSort() == Type.ARRAY) type(t.getDescriptor());
        }

        private void handle(Handle h) {
            touch(h.getOwner());
            descriptor(h.getDesc().startsWith("(") ? h.getDesc() : h.getDesc());
            if (h.getTag() <= Opcodes.H_PUTSTATIC) return;
            // A method reference to an event method needs the event to be called, which only data generation makes.
            if (!data && takesEvent(h.getDesc())) return;
            if (h.getTag() == Opcodes.H_NEWINVOKESPECIAL) instantiate(h.getOwner());
            reach(h.getOwner(), h.getName() + h.getDesc());
        }

        private void constant(Object cst) {
            if (cst instanceof Type t) {
                if (t.getSort() == Type.METHOD) descriptor(t.getDescriptor());
                else {
                    type(t.getSort() == Type.OBJECT ? t.getInternalName() : t.getDescriptor());
                    // Reflection may make and call anything it is handed.
                    if (t.getSort() == Type.OBJECT && classes.containsKey(t.getInternalName())) entry(t.getInternalName());
                }
            } else if (cst instanceof Handle h) handle(h);
            else if (cst instanceof String s && s.length() < 300) {
                Set<String> named = new HashSet<>();
                names(s, named);
                for (String n : named) entry(n);
            }
        }

        private void visit(ClassNode c, String key) {
            for (MethodNode m : c.methods) {
                if (!key.equals(key(m))) continue;
                descriptor(m.desc);
                for (TryCatchBlockNode t : m.tryCatchBlocks) type(t.type);
                for (AbstractInsnNode insn : m.instructions) {
                    if (insn instanceof MethodInsnNode call) {
                        type(call.owner);
                        descriptor(call.desc);
                        if (call.name.equals("<init>")) instantiate(call.owner);
                        reach(call.owner, call.name + call.desc);
                    } else if (insn instanceof FieldInsnNode f) {
                        type(f.owner);
                        descriptor(f.desc);
                        touch(f.owner);
                    } else if (insn instanceof TypeInsnNode t) {
                        type(t.desc);
                        if (t.getOpcode() == Opcodes.NEW) instantiate(t.desc);
                    } else if (insn instanceof MultiANewArrayInsnNode a) {
                        type(a.desc);
                    } else if (insn instanceof LdcInsnNode ldc) {
                        constant(ldc.cst);
                    } else if (insn instanceof InvokeDynamicInsnNode indy) {
                        descriptor(indy.desc);
                        handle(indy.bsm);
                        for (Object a : indy.bsmArgs) constant(a);
                    }
                }
            }
        }
    }

    private static boolean takesEvent(String desc) {
        if (!desc.startsWith("(")) return false;
        for (Type t : Type.getArgumentTypes(desc)) if (t.getSort() == Type.OBJECT && EVENTS.contains(t.getInternalName())) return true;
        return false;
    }

    // ---- applying the result ----

    /** Gives methods only data generation calls a body that throws. Returns the class unchanged if it has none. */
    byte[] strip(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode m : node.methods) {
            if (!methodsOnly.contains(node.name + "." + key(m)) || (m.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) != 0) continue;
            throwing(node.name, m);
            changed = true;
        }
        if (!changed) return bytes;
        ClassWriter w = new ClassWriter(0);
        node.accept(w);
        return w.toByteArray();
    }

    static void throwing(String owner, MethodNode m) {
        m.instructions.clear();
        m.tryCatchBlocks.clear();
        m.localVariables = null;
        m.visibleLocalVariableAnnotations = null;
        m.invisibleLocalVariableAnnotations = null;
        m.instructions.add(new TypeInsnNode(Opcodes.NEW, "java/lang/UnsupportedOperationException"));
        m.instructions.add(new InsnNode(Opcodes.DUP));
        m.instructions.add(new LdcInsnNode("UniversalCraft: " + owner.replace('/', '.') + "." + m.name
                + " is only used to generate data files, which a game never does"));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "java/lang/UnsupportedOperationException", "<init>", "(Ljava/lang/String;)V", false));
        m.instructions.add(new InsnNode(Opcodes.ATHROW));
        m.maxStack = 3;
        m.maxLocals = (Type.getArgumentsAndReturnSizes(m.desc) >> 2) - ((m.access & Opcodes.ACC_STATIC) != 0 ? 1 : 0);
    }

    /** The mod class a problem report is about, or null. */
    String subject(String problem) {
        Matcher m = Pattern.compile("\\((?:used by|in) ([\\w/.$]+)").matcher(problem);
        String token = m.find() ? m.group(1) : null;
        if (token == null) {
            Matcher start = Pattern.compile("^(?:override no longer called: )?([\\w/.$]+)").matcher(problem);
            token = start.find() ? start.group(1) : null;
        }
        if (token == null) return null;
        for (String t = token; ; ) {
            if (classes.containsKey(t.replace('.', '/'))) return t.replace('.', '/');
            int dot = t.lastIndexOf('.');
            if (dot < 0) return null;
            t = t.substring(0, dot);
        }
    }

    /** Moves problems in data generation only classes from blockers to one warning. */
    void demote(Report report, Set<String> files) {
        long stripped = methodsOnly.stream().filter(m -> files.contains(m.substring(0, m.indexOf('.')) + ".class")).count();
        if (stripped > 0) report.warnings.add(stripped + " methods that only data generation calls now throw if called");
        List<String> moved = new ArrayList<>();
        report.blockers.removeIf(b -> {
            String s = subject(b);
            if (s == null || !classesOnly.contains(s)) return false;
            moved.add(b);
            return true;
        });
        if (moved.isEmpty()) return;
        // screens33: for checking tools that compare the converted jar with the report (tools\linkscan.ps1).
        if (System.getProperty("universalcraft.datagen.list") != null) moved.forEach(b -> System.out.println("datagen-only " + b));
        report.warnings.add(moved.size() + " problems are in code that only generates data files and never runs in a game, e.g. "
                + moved.get(0));
    }
}
