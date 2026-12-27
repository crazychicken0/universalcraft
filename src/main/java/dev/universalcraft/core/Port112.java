package dev.universalcraft.core;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.commons.SimpleRemapper;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Converts a Fabric 1.21.10 mod to Legacy Fabric 1.12.2 (Java 8). Steps, each class:
 * <ol>
 * <li>Fabric intermediary 1.21.10 names become yarn 1.21.10 names (a readable, neutral namespace).</li>
 * <li>Class rules from {@code /universalcraft/legacy112/port.rules} replace classes 1.12.2 lacks.</li>
 * <li>{@link Downlevel} makes the class file Java 8.</li>
 * <li>call/new rules; calls to JDK 9+ members get backports from the runtime's {@code rt/Jdk} where it has one.</li>
 * <li>Every reference left must exist, with the same name and descriptor, in yarn 1.12.2, Java 8, the 1.12.2 server's
 *     libraries, Fabric Loader, the UniversalCraft 1.12.2 runtime or the mod itself. So must every game method the
 *     mod overrode. Otherwise the mod is refused with the list.</li>
 * <li>Yarn 1.12.2 names become Legacy Fabric intermediary names, which is what runs.</li>
 * </ol>
 * A name that is the same in both yarn versions is taken to mean the same thing: yarn's names were carried forward
 * from 1.14 on both sides, but that is an assumption, reported as such.
 *
 * <pre>java -cp universalcraft-cli.jar dev.universalcraft.core.Port112 CACHE JAVA8_RT.jar RUNTIME_NAMED.jar IN.jar OUT.jar [--force]</pre>
 */
public final class Port112 {
    private record Call(String owner, String name, String desc) { }

    private final Legacy112 legacy;
    private final Game modern;
    private final Map<String, ClassInfo> universe = new HashMap<>();
    private final Set<String> runtimeClasses = new LinkedHashSet<>();
    private final Map<String, String> classRules = new HashMap<>();
    private final Map<String, Call> callRules = new HashMap<>();
    private final Map<String, Call> newRules = new HashMap<>();
    final List<String> problems = new ArrayList<>();
    final List<String> notes = new ArrayList<>();

    Port112(Path cache, Path rt, Path runtime) throws IOException {
        legacy = new Legacy112(cache);
        modern = new Game("1.21.10", cache);
        universe.putAll(legacy.named);
        addJar(Files.readAllBytes(rt), null);
        // The 1.12.2 server bundles its libraries (log4j, guava, gson, netty, fastutil...).
        addJar(Files.readAllBytes(cache.resolve(Legacy112.VERSION + "-server.jar")), "lib");
        addJar(Files.readAllBytes(runtime), "runtime");
        String loader = System.getProperty("uc.loader");
        if (loader != null) addJar(Files.readAllBytes(Path.of(loader)), null);
        readRules();
    }

    private void addJar(byte[] jar, String kind) throws IOException {
        for (var e : Game.unzip(jar).entrySet()) {
            String n = e.getKey();
            if (!n.endsWith(".class") || n.startsWith("META-INF/")) continue;
            if ("lib".equals(kind) && (!n.contains("/") || n.startsWith("net/minecraft/"))) continue;
            ClassInfo c = ClassInfo.read(e.getValue());
            universe.putIfAbsent(c.name, c);
            if ("runtime".equals(kind)) runtimeClasses.add(c.name);
        }
    }

    private void readRules() throws IOException {
        var in = Port112.class.getResourceAsStream("/universalcraft/legacy112/port.rules");
        if (in == null) throw new IOException("port.rules is missing from the jar");
        try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            for (String line; (line = r.readLine()) != null; ) {
                int hash = line.indexOf('#');
                if (hash >= 0) line = line.substring(0, hash);
                String[] p = line.trim().split("\\s+");
                if (p.length < 3) continue;
                switch (p[0]) {
                    case "class" -> classRules.put(p[1], p[2]);
                    case "call" -> callRules.put(p[1], target(p[1], p[2], false));
                    case "new" -> newRules.put(p[1], target(p[1], p[2], true));
                    default -> throw new IOException("Unknown rule: " + line);
                }
            }
        }
    }

    /** The static shim for OWNER.name(desc): receiver first for an instance method; a factory returns OWNER. */
    private Call target(String member, String shim, boolean factory) {
        int paren = member.indexOf('('), dot = member.lastIndexOf('.', paren);
        String owner = factory ? member.substring(0, paren) : member.substring(0, dot);
        String desc = member.substring(paren);
        if (factory) desc = desc.substring(0, desc.indexOf(')') + 1) + "L" + owner + ";";
        int sd = shim.lastIndexOf('.');
        return new Call(shim.substring(0, sd), shim.substring(sd + 1), desc);
    }

    public static void main(String[] args) throws IOException {
        Path cache = Path.of(args[0]), rt = Path.of(args[1]), runtime = Path.of(args[2]), in = Path.of(args[3]), out = Path.of(args[4]);
        boolean force = args.length > 5 && args[5].equals("--force");
        Port112 p = new Port112(cache, rt, runtime);
        Map<String, byte[]> result = p.convert(Files.readAllBytes(in));
        p.notes.forEach(n -> System.out.println("note: " + n));
        new TreeSet<>(p.problems).forEach(n -> System.out.println("PROBLEM: " + n));
        if (!p.problems.isEmpty() && !force) {
            System.out.println("Refused: " + new TreeSet<>(p.problems).size() + " problems");
            System.exit(2);
        }
        zip(out, result);
        System.out.println("Converted " + in.getFileName() + " -> " + out + (p.problems.isEmpty() ? "" : " (forced)"));
    }

    Map<String, byte[]> convert(byte[] jar) throws IOException {
        Map<String, byte[]> files = Game.unzip(jar);
        Map<String, byte[]> out = new LinkedHashMap<>();
        // Pass 1: the mod's own classes, under intermediary, for walking hierarchies while renaming.
        Map<String, ClassInfo> ownInt = new HashMap<>();
        files.forEach((n, b) -> { if (n.endsWith(".class") && !n.startsWith("META-INF/")) { ClassInfo c = ClassInfo.read(b); ownInt.put(c.name, c); } });
        Names yarn = legacy.yarn121;
        Remapper toYarn = yarn.remapper(n -> ownInt.containsKey(n) ? ownInt.get(n) : modern.classes.get(n));
        Remapper rules = new SimpleRemapper(classRules);
        Map<String, ClassNode> nodes = new LinkedHashMap<>();
        Map<String, List<String>> overrides = new HashMap<>();
        for (var e : files.entrySet()) {
            String n = e.getKey();
            if (!n.endsWith(".class") || n.startsWith("META-INF/")) continue;
            ClassNode a = new ClassNode();
            new ClassReader(e.getValue()).accept(new ClassRemapper(a, toYarn), 0);
            ClassNode c = new ClassNode();
            a.accept(new ClassRemapper(c, rules));
            // Methods declared under an intermediary name override a game method; it must still exist in 1.12.2.
            ClassNode raw = new ClassNode();
            new ClassReader(e.getValue()).accept(raw, ClassReader.SKIP_CODE);
            List<String> ov = new ArrayList<>();
            for (MethodNode m : raw.methods) {
                if (m.name.startsWith("method_")) {
                    ov.add(toYarn.mapMethodName(raw.name, m.name, m.desc) + rules.mapMethodDesc(toYarn.mapMethodDesc(m.desc)));
                }
            }
            overrides.put(c.name, ov);
            nodes.put(c.name, c);
        }
        Map<String, ClassInfo> ownNamed = new HashMap<>();
        Function<String, ClassInfo> lookup = n -> ownNamed.containsKey(n) ? ownNamed.get(n) : universe.get(n);
        for (ClassNode c : nodes.values()) {
            Downlevel.apply(c, problems);
            for (MethodNode m : c.methods) rewrite(c, m);
            ClassWriter w = new ClassWriter(0);
            c.accept(w);
            ownNamed.put(c.name, ClassInfo.read(w.toByteArray()));
        }
        for (ClassNode c : nodes.values()) {
            for (MethodNode m : c.methods) { jdk(c, m, lookup); fixKinds(m, lookup); }
            verify(c, lookup, overrides.getOrDefault(c.name, List.of()), nodes);
        }
        // Last: yarn 1.12.2 names to the intermediary names Legacy Fabric runs under.
        Remapper toInt = legacy.namedToIntNames.remapper(lookup);
        for (ClassNode c : nodes.values()) {
            ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            c.accept(new ClassRemapper(w, toInt));
            out.put(toInt.mapType(c.name) + ".class", w.toByteArray());
        }
        for (var e : files.entrySet()) {
            String n = e.getKey();
            if (n.endsWith(".class") && !n.startsWith("META-INF/")) continue;
            if (n.startsWith("META-INF/") && (n.endsWith(".SF") || n.endsWith(".RSA") || n.endsWith(".DSA"))) continue;
            out.put(n, n.equals("fabric.mod.json") ? modJson(e.getValue()) : e.getValue());
        }
        return out;
    }

    private byte[] modJson(byte[] in) {
        JsonObject j = JsonParser.parseString(new String(in, StandardCharsets.UTF_8)).getAsJsonObject();
        if (j.has("mixins")) problems.add("fabric.mod.json: mixins are not converted for 1.12.2 yet");
        if (j.has("accessWidener")) problems.add("fabric.mod.json: access wideners are not converted for 1.12.2 yet");
        JsonObject d = j.has("depends") ? j.getAsJsonObject("depends") : new JsonObject();
        d.remove("java");
        d.remove("fabric");
        d.remove("fabric-api");
        d.addProperty("minecraft", Legacy112.VERSION);
        d.addProperty("universalcraft", "*");
        j.add("depends", d);
        notes.add("fabric.mod.json now depends on minecraft " + Legacy112.VERSION + " and universalcraft; java and fabric-api removed");
        return new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(j).getBytes(StandardCharsets.UTF_8);
    }

    /** call and new rules. */
    private void rewrite(ClassNode c, MethodNode m) {
        Deque<TypeInsnNode> pending = new ArrayDeque<>();
        for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn instanceof TypeInsnNode t && t.getOpcode() == Opcodes.NEW) { pending.push(t); continue; }
            if (!(insn instanceof MethodInsnNode mi)) continue;
            if (mi.name.equals("<init>") && mi.getOpcode() == Opcodes.INVOKESPECIAL) {
                TypeInsnNode made = !pending.isEmpty() && pending.peek().desc.equals(mi.owner) ? pending.pop() : null;
                Call r = newRules.get(mi.owner + mi.desc);
                if (r == null) continue;
                if (made == null) {
                    problems.add(c.name + "." + m.name + ": super(...) to " + mi.owner + mi.desc + " (only `new` is translated)");
                    continue;
                }
                AbstractInsnNode dup = made.getNext();
                boolean straight = dup.getOpcode() == Opcodes.DUP;
                for (AbstractInsnNode i = dup; straight && i != mi; i = i.getNext()) {
                    if (i instanceof LabelNode || i instanceof FrameNode) straight = false;
                }
                if (!straight) {
                    problems.add(c.name + "." + m.name + ": `new " + mi.owner + "` with branches among its arguments");
                    continue;
                }
                m.instructions.remove(dup);
                m.instructions.remove(made);
                mi.setOpcode(Opcodes.INVOKESTATIC);
                mi.owner = r.owner;
                mi.name = r.name;
                mi.desc = r.desc;
                mi.itf = false;
                continue;
            }
            Call r = callRules.get(mi.owner + "." + mi.name + mi.desc);
            if (r != null) {
                String desc = mi.getOpcode() == Opcodes.INVOKESTATIC ? mi.desc : "(L" + mi.owner + ";" + mi.desc.substring(1);
                mi.setOpcode(Opcodes.INVOKESTATIC);
                mi.owner = r.owner;
                mi.name = r.name;
                mi.desc = desc;
                mi.itf = false;
            }
        }
    }

    /** Calls to JDK members Java 8 lacks go to {@code rt/Jdk.Owner_name} when the runtime has one. */
    private void jdk(ClassNode c, MethodNode m, Function<String, ClassInfo> lookup) {
        for (AbstractInsnNode insn : m.instructions) {
            if (!(insn instanceof MethodInsnNode mi) || !isJdk(mi.owner) || mi.name.equals("<init>")) continue;
            if (signaturePolymorphic(mi.owner, mi.name) || hasMethod(lookup, mi.owner, mi.name + mi.desc)) continue;
            String desc = mi.getOpcode() == Opcodes.INVOKESTATIC ? mi.desc : "(L" + mi.owner + ";" + mi.desc.substring(1);
            String name = mi.owner.substring(mi.owner.lastIndexOf('/') + 1).replace('$', '_') + "_" + mi.name;
            ClassInfo shim = universe.get(Downlevel.RT + "Jdk");
            if (shim != null && shim.methods.containsKey(name + desc)) {
                notes.add("backport " + mi.owner + "." + mi.name + mi.desc + " -> rt/Jdk." + name);
                mi.setOpcode(Opcodes.INVOKESTATIC);
                mi.owner = Downlevel.RT + "Jdk";
                mi.name = name;
                mi.desc = desc;
                mi.itf = false;
            }
        }
    }

    /** A class rule may turn an interface into a class or back (Registry is an interface, its stand-in a class). */
    private static void fixKinds(MethodNode m, Function<String, ClassInfo> lookup) {
        for (AbstractInsnNode insn : m.instructions) {
            if (!(insn instanceof MethodInsnNode mi) || mi.owner.startsWith("[")) continue;
            ClassInfo owner = lookup.apply(mi.owner);
            if (owner == null) continue;
            boolean itf = owner.isInterface();
            mi.itf = itf;
            if (itf && mi.getOpcode() == Opcodes.INVOKEVIRTUAL) mi.setOpcode(Opcodes.INVOKEINTERFACE);
            if (!itf && mi.getOpcode() == Opcodes.INVOKEINTERFACE) mi.setOpcode(Opcodes.INVOKEVIRTUAL);
        }
    }

    private static boolean isJdk(String owner) {
        return owner.startsWith("java/") || owner.startsWith("javax/") || owner.startsWith("jdk/") || owner.startsWith("sun/");
    }

    private static boolean signaturePolymorphic(String owner, String name) {
        return (owner.equals("java/lang/invoke/MethodHandle") && (name.equals("invoke") || name.equals("invokeExact")))
                || owner.equals("java/lang/invoke/VarHandle");
    }

    private void verify(ClassNode c, Function<String, ClassInfo> lookup, List<String> overrides, Map<String, ClassNode> own) {
        Set<String> seen = new java.util.HashSet<>();
        java.util.function.Consumer<String> cls = n -> {
            if (n == null) return;
            while (n.startsWith("[")) n = n.substring(1);
            if (n.startsWith("L") && n.endsWith(";")) n = n.substring(1, n.length() - 1);
            if (n.length() == 1 && "ZBCSIJFDV".contains(n)) return;
            if (!own.containsKey(n) && lookup.apply(n) == null && seen.add("c" + n)) problems.add(c.name + ": class " + n + " does not exist on 1.12.2");
        };
        java.util.function.Consumer<Type> type = new java.util.function.Consumer<>() {
            public void accept(Type t) {
                switch (t.getSort()) {
                    case Type.ARRAY -> accept(t.getElementType());
                    case Type.OBJECT -> cls.accept(t.getInternalName());
                    case Type.METHOD -> { for (Type a : t.getArgumentTypes()) accept(a); accept(t.getReturnType()); }
                    default -> { }
                }
            }
        };
        cls.accept(c.superName);
        c.interfaces.forEach(cls);
        c.fields.forEach(f -> type.accept(Type.getType(f.desc)));
        for (MethodNode m : c.methods) {
            type.accept(Type.getMethodType(m.desc));
            for (AbstractInsnNode insn : m.instructions) {
                if (insn instanceof MethodInsnNode mi) {
                    type.accept(Type.getMethodType(mi.desc));
                    if (mi.owner.startsWith("[")) continue;
                    cls.accept(mi.owner);
                    if (signaturePolymorphic(mi.owner, mi.name)) continue;
                    if (!hasMethod(lookup, mi.owner, mi.name + mi.desc) && seen.add(mi.owner + mi.name + mi.desc)) {
                        problems.add(c.name + ": method " + mi.owner + "." + mi.name + mi.desc + " does not exist on 1.12.2" + where(mi.owner));
                    }
                } else if (insn instanceof FieldInsnNode fi) {
                    type.accept(Type.getType(fi.desc));
                    cls.accept(fi.owner);
                    if (!hasField(lookup, fi.owner, fi.name + ":" + fi.desc) && seen.add(fi.owner + fi.name + fi.desc)) {
                        problems.add(c.name + ": field " + fi.owner + "." + fi.name + ":" + fi.desc + " does not exist on 1.12.2" + where(fi.owner));
                    }
                } else if (insn instanceof TypeInsnNode ti) {
                    type.accept(Type.getObjectType(ti.desc));
                } else if (insn instanceof LdcInsnNode ld && ld.cst instanceof Type t) {
                    type.accept(t);
                } else if (insn instanceof InvokeDynamicInsnNode id) {
                    type.accept(Type.getMethodType(id.desc));
                    for (Object a : id.bsmArgs) if (a instanceof Handle h) {
                        cls.accept(h.getOwner());
                        boolean field = h.getTag() <= Opcodes.H_PUTSTATIC;
                        if (field ? !hasField(lookup, h.getOwner(), h.getName() + ":" + h.getDesc())
                                : !hasMethod(lookup, h.getOwner(), h.getName() + h.getDesc())) {
                            problems.add(c.name + ": method reference " + h.getOwner() + "." + h.getName() + h.getDesc() + " does not exist on 1.12.2");
                        }
                    }
                }
            }
        }
        for (String o : overrides) {
            if (o == null) continue;
            boolean found = false;
            for (String a : Names.ancestors(c.superName, lookup)) {
                ClassInfo i = lookup.apply(a);
                if (i != null && i.methods.containsKey(o)) { found = true; break; }
            }
            for (String itf : c.interfaces) for (String a : Names.ancestors(itf, lookup)) {
                ClassInfo i = lookup.apply(a);
                if (i != null && i.methods.containsKey(o)) found = true;
            }
            if (!found) problems.add(c.name + ": overrides game method " + o + ", which 1.12.2 would never call");
        }
    }

    private String where(String owner) {
        return runtimeClasses.contains(owner) ? " (UniversalCraft runtime lacks it)" : "";
    }

    private static boolean hasMethod(Function<String, ClassInfo> lookup, String owner, String key) {
        for (String a : Names.ancestors(owner, lookup)) {
            ClassInfo i = lookup.apply(a);
            if (i != null && i.methods.containsKey(key)) return true;
        }
        // Interfaces inherit Object's public methods.
        ClassInfo o = lookup.apply("java/lang/Object");
        return o != null && o.methods.containsKey(key);
    }

    private static boolean hasField(Function<String, ClassInfo> lookup, String owner, String key) {
        for (String a : Names.ancestors(owner, lookup)) {
            ClassInfo i = lookup.apply(a);
            if (i != null && i.fields.containsKey(key)) return true;
        }
        return false;
    }

    static void zip(Path to, Map<String, byte[]> files) throws IOException {
        Files.createDirectories(to.toAbsolutePath().getParent());
        try (OutputStream os = Files.newOutputStream(to); ZipOutputStream z = new ZipOutputStream(os)) {
            for (var e : files.entrySet()) {
                z.putNextEntry(new ZipEntry(e.getKey()));
                z.write(e.getValue());
                z.closeEntry();
            }
        }
    }
}
