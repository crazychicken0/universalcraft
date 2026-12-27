package dev.universalcraft.core;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.MultiANewArrayInsnNode;
import org.objectweb.asm.tree.TypeInsnNode;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;

/**
 * Measures how much of a set of Mojang-named (NeoForge 1.21.1) mods has any counterpart in Minecraft 1.12.2.
 * Names are bridged through CC0 mappings only: Mojang 1.21.1 -> Fabric intermediary 1.21.1 -> Fabric yarn 1.21.1,
 * and Legacy Fabric yarn 1.12.2 -> Legacy Fabric intermediary 1.12.2 -> the 1.12.2 jar. Matching is by yarn name
 * (and, for members, by descriptor translated the same way), so it is a name-level estimate, not proof of meaning.
 *
 * <pre>java -cp universalcraft-cli.jar dev.universalcraft.core.Gap112 cache dl java8-rt.jar out.txt jars...</pre>
 * {@code dl} holds 1.12.2-client.jar, int-v2.tiny (LF intermediary), yarn604.tiny (LF yarn), yarn121.tiny.
 */
public final class Gap112 {
    private Gap112() { }

    public static void main(String[] args) throws IOException {
        Path cache = Path.of(args[0]), dl = Path.of(args[1]), rt = Path.of(args[2]), out = Path.of(args[3]);
        Map<String, ClassNode> mod = new HashMap<>();
        Map<String, Integer> versions = new TreeMap<>();
        Map<String, String> origin = new HashMap<>();
        Map<String, Integer> resources = new TreeMap<>();
        for (int i = 4; i < args.length; i++) {
            Path p = Path.of(args[i]);
            load(p.getFileName().toString(), Files.readAllBytes(p), mod, versions, origin, resources);
        }

        // ---- the 1.21.1 side, Mojang -> intermediary -> yarn ----
        Game g121 = new Game("1.21.1", cache);
        Game.Mojang moj = g121.mojang();
        Remapper mojToInt = moj.toIntermediary().remapper(moj.classes()::get);
        Names yarn121 = Names.tiny(read(dl.resolve("yarn121.tiny")));
        Remapper intToYarn121 = yarn121.remapper(g121.classes::get);

        // ---- the 1.12.2 side, obf -> LF intermediary -> LF yarn ----
        Map<String, ClassInfo> obf112 = new HashMap<>();
        for (var e : Game.unzip(Files.readAllBytes(dl.resolve("1.12.2-client.jar"))).entrySet()) {
            if (!e.getKey().endsWith(".class")) continue;
            ClassInfo c = ClassInfo.read(e.getValue());
            obf112.put(c.name, c);
        }
        Remapper obfToInt = Names.tiny(read(dl.resolve("int-v2.tiny"))).remapper(obf112::get);
        Map<String, ClassInfo> int112 = new HashMap<>();
        obf112.values().forEach(c -> { ClassInfo m = Game.remap(c, obfToInt); int112.put(m.name, m); });
        Remapper intToYarn112 = Names.tiny(read(dl.resolve("yarn604.tiny"))).remapper(int112::get);
        Map<String, ClassInfo> y112 = new HashMap<>();
        int112.values().forEach(c -> { ClassInfo m = Game.remap(c, intToYarn112); y112.put(m.name, m); });
        Map<String, List<String>> y112Simple = new HashMap<>();
        y112.keySet().forEach(n -> y112Simple.computeIfAbsent(simple(n), k -> new ArrayList<>()).add(n));

        // ---- Java 8 class library ----
        Map<String, ClassInfo> java8 = new HashMap<>();
        for (var e : Game.unzip(Files.readAllBytes(rt)).entrySet()) {
            if (e.getKey().endsWith(".class")) { ClassInfo c = ClassInfo.read(e.getValue()); java8.put(c.name, c); }
        }

        // ---- collect references ----
        Set<String> classRefs = new HashSet<>();
        Map<String, Set<String>> memberRefs = new HashMap<>(); // owner -> name+desc or name:desc
        Map<String, Integer> features = new TreeMap<>();
        Map<String, Set<String>> mixinTargets = new TreeMap<>();
        for (ClassNode c : mod.values()) scan(c, mod, classRefs, memberRefs, features, mixinTargets);

        try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(out))) {
            w.println("# Gap from NeoForge 1.21.1 mods to Minecraft 1.12.2 (measured by " + Gap112.class.getSimpleName() + ")");
            w.println("Inputs (including nested jars): " + origin.values().stream().distinct().sorted().toList());
            w.println("Mod classes: " + mod.size());
            w.println("Class-file major versions: " + versions);
            w.println("Resources by kind: " + resources);
            w.println();
            w.println("## Java features that Java 8 (class version 52) lacks, as occurrences");
            features.forEach((k, v) -> w.println("  " + k + ": " + v));

            // Group refs by namespace.
            Map<String, Set<String>> byNs = new TreeMap<>();
            for (String c : classRefs) byNs.computeIfAbsent(namespace(c, g121, moj), k -> new HashSet<>()).add(c);
            w.println();
            w.println("## Referenced classes outside the mods, by namespace");
            byNs.forEach((k, v) -> {
                int members = v.stream().mapToInt(c -> memberRefs.getOrDefault(c, Set.of()).size()).sum();
                w.println("  " + k + ": " + v.size() + " classes, " + members + " members");
            });

            // ---- Java library check ----
            w.println();
            w.println("## JDK references missing from Java 8");
            int jdkMissingC = 0, jdkMissingM = 0, jdkM = 0;
            List<String> jdkLines = new ArrayList<>();
            for (String c : byNs.getOrDefault("jdk", Set.of())) {
                ClassInfo info = java8.get(c);
                if (info == null) { jdkMissingC++; jdkLines.add("class " + c); continue; }
                for (String m : memberRefs.getOrDefault(c, Set.of())) {
                    jdkM++;
                    if (!has(java8::get, c, m)) { jdkMissingM++; jdkLines.add("member " + c + "." + m); }
                }
            }
            w.println("  classes missing: " + jdkMissingC + " of " + byNs.getOrDefault("jdk", Set.of()).size()
                    + "; members missing: " + jdkMissingM + " of " + jdkM);
            jdkLines.stream().sorted().forEach(l -> w.println("    " + l));

            // ---- game check ----
            Set<String> game = byNs.getOrDefault("game", Set.of());
            int exact = 0, bySimple = 0, none = 0, mExact = 0, mName = 0, mNone = 0, mTotal = 0, mOwnerless = 0;
            Map<String, int[]> perPackage = new TreeMap<>();
            List<String> noneList = new ArrayList<>(), simpleList = new ArrayList<>();
            Map<String, Integer> usage = new HashMap<>();
            for (ClassNode c : mod.values()) countUsage(c, game, usage);
            for (String c : game) {
                String inter = mojToInt.mapType(c);
                String y = intToYarn121.mapType(inter);
                String target = y112.containsKey(y) ? y : null;
                String pkg = c.substring(0, c.lastIndexOf('/'));
                int[] pp = perPackage.computeIfAbsent(pkg, k -> new int[3]);
                if (target != null) { exact++; pp[0]++; }
                else {
                    List<String> s = y112Simple.getOrDefault(simple(y), List.of());
                    if (s.size() == 1) { bySimple++; pp[1]++; target = s.get(0); simpleList.add(c + " = " + y + " ~ " + target); }
                    else { none++; pp[2]++; noneList.add(usage.getOrDefault(c, 0) + "\t" + c + " (" + y + ")"); }
                }
                for (String m : memberRefs.getOrDefault(c, Set.of())) {
                    mTotal++;
                    if (target == null) { mOwnerless++; mNone++; continue; }
                    boolean method = m.indexOf('(') >= 0;
                    String name = method ? m.substring(0, m.indexOf('(')) : m.substring(0, m.indexOf(':'));
                    String desc = method ? m.substring(m.indexOf('(')) : m.substring(m.indexOf(':') + 1);
                    String yName, yDesc;
                    if (method) {
                        yName = name.startsWith("<") ? name : intToYarn121.mapMethodName(inter,
                                mojToInt.mapMethodName(c, name, desc), mojToInt.mapMethodDesc(desc));
                        yDesc = intToYarn121.mapMethodDesc(mojToInt.mapMethodDesc(desc));
                    } else {
                        yName = intToYarn121.mapFieldName(inter, mojToInt.mapFieldName(c, name, desc), mojToInt.mapDesc(desc));
                        yDesc = intToYarn121.mapDesc(mojToInt.mapDesc(desc));
                    }
                    String key = method ? yName + yDesc : yName + ":" + yDesc;
                    if (has(y112::get, target, key)) mExact++;
                    else if (hasName(y112::get, target, yName, method)) mName++;
                    else mNone++;
                }
            }
            w.println();
            w.println("## Game classes (Mojang 1.21.1 names, incl. blaze3d/math) and their 1.12.2 counterparts by yarn name");
            w.println("  classes: " + game.size() + "; same yarn name in 1.12.2: " + exact + "; same simple name (unique): "
                    + bySimple + "; none: " + none);
            w.println("  members: " + mTotal + "; same name and descriptor: " + mExact + "; same name only: " + mName
                    + "; none: " + mNone + " (of which owner has no counterpart: " + mOwnerless + ")");
            w.println();
            w.println("## Per package: [same name, simple-name match, none]");
            perPackage.forEach((k, v) -> w.println("  " + k + ": " + v[0] + " " + v[1] + " " + v[2]));
            w.println();
            w.println("## Mixins: " + mixinTargets.size() + " mixin classes; targets with no 1.12.2 counterpart");
            Map<String, Integer> targetCount = new TreeMap<>();
            mixinTargets.values().forEach(s -> s.forEach(t -> targetCount.merge(t, 1, Integer::sum)));
            int tMissing = 0, tGame = 0;
            for (var e : targetCount.entrySet()) {
                String t = e.getKey();
                if (!namespace(t, g121, moj).equals("game")) continue;
                tGame++;
                String y = intToYarn121.mapType(mojToInt.mapType(t));
                if (!y112.containsKey(y) && y112Simple.getOrDefault(simple(y), List.of()).size() != 1) {
                    tMissing++;
                    w.println("    " + e.getValue() + "\t" + t);
                }
            }
            w.println("  distinct game targets: " + tGame + "; without counterpart: " + tMissing);
            w.println();
            w.println("## Game classes with no counterpart, by number of referencing mod classes");
            noneList.sort((a, b) -> Integer.parseInt(b.split("\t")[0]) - Integer.parseInt(a.split("\t")[0]));
            noneList.forEach(l -> w.println("  " + l));
            w.println();
            w.println("## Simple-name matches (check by hand)");
            simpleList.stream().sorted().forEach(l -> w.println("  " + l));
            for (String ns : List.of("neoforge", "library")) {
                w.println();
                w.println("## " + ns + " classes referenced");
                Map<String, Integer> pk = new TreeMap<>();
                byNs.getOrDefault(ns, Set.of()).forEach(c -> pk.merge(prefix(c), 1, Integer::sum));
                pk.forEach((k, v) -> w.println("  " + k + ": " + v));
            }
        }
    }

    private static String prefix(String c) {
        String[] p = c.split("/");
        return p.length > 3 ? p[0] + "/" + p[1] + "/" + p[2] : c.substring(0, Math.max(0, c.lastIndexOf('/')));
    }

    private static String simple(String n) {
        return n.substring(n.lastIndexOf('/') + 1);
    }

    private static List<String> read(Path p) throws IOException {
        List<String> l = new ArrayList<>(Files.readAllLines(p));
        if (!l.isEmpty() && l.get(0).startsWith("\uFEFF")) l.set(0, l.get(0).substring(1));
        l.removeIf(String::isEmpty);
        return l;
    }

    private static String namespace(String c, Game g, Game.Mojang moj) {
        if (c.startsWith("java/") || c.startsWith("javax/") || c.startsWith("jdk/") || c.startsWith("sun/")) return "jdk";
        if (moj.classes().containsKey(c)) return "game";
        if (c.startsWith("net/neoforged/")) return "neoforge";
        return "library";
    }

    private static boolean has(Function<String, ClassInfo> lookup, String owner, String key) {
        for (String a : Names.ancestors(owner, lookup)) {
            ClassInfo i = lookup.apply(a);
            if (i == null) continue;
            if (key.indexOf('(') >= 0 ? i.methods.containsKey(key) : i.fields.containsKey(key)) return true;
        }
        return false;
    }

    private static boolean hasName(Function<String, ClassInfo> lookup, String owner, String name, boolean method) {
        for (String a : Names.ancestors(owner, lookup)) {
            ClassInfo i = lookup.apply(a);
            if (i == null) continue;
            for (String k : method ? i.methods.keySet() : i.fields.keySet()) {
                if (k.startsWith(name + (method ? "(" : ":"))) return true;
            }
        }
        return false;
    }

    private static void load(String name, byte[] jar, Map<String, ClassNode> mod, Map<String, Integer> versions,
                             Map<String, String> origin, Map<String, Integer> resources) throws IOException {
        for (var e : Game.unzip(jar).entrySet()) {
            String n = e.getKey();
            if (n.endsWith(".jar")) { load(n.substring(n.lastIndexOf('/') + 1), e.getValue(), mod, versions, origin, resources); continue; }
            if (n.endsWith(".class")) {
                if (n.startsWith("META-INF/versions/")) continue;
                ClassNode c = new ClassNode();
                new ClassReader(e.getValue()).accept(c, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                if (mod.putIfAbsent(c.name, c) == null) {
                    versions.merge(name + ":" + (c.version & 0xFFFF), 1, Integer::sum);
                    origin.put(c.name, name);
                }
                continue;
            }
            String[] p = n.split("/");
            String kind;
            if (p.length > 2 && (p[0].equals("data") || p[0].equals("assets"))) kind = p[0] + "/" + p[2];
            else if (n.endsWith(".so") || n.endsWith(".dll") || n.endsWith(".dylib")) kind = "native";
            else continue;
            resources.merge(kind, 1, Integer::sum);
        }
    }

    private static void countUsage(ClassNode c, Set<String> game, Map<String, Integer> usage) {
        Set<String> seen = new HashSet<>();
        Set<String> classRefs = new HashSet<>();
        scan(c, Map.of(), classRefs, new HashMap<>(), new TreeMap<>(), new TreeMap<>());
        for (String r : classRefs) if (game.contains(r) && seen.add(r)) usage.merge(r, 1, Integer::sum);
    }

    private static void scan(ClassNode c, Map<String, ClassNode> mod, Set<String> classes, Map<String, Set<String>> members,
                             Map<String, Integer> features, Map<String, Set<String>> mixins) {
        Function<String, Boolean> external = n -> n != null && !mod.containsKey(n);
        Set<String> local = new HashSet<>();
        java.util.function.Consumer<Type> type = new java.util.function.Consumer<>() {
            public void accept(Type t) {
                switch (t.getSort()) {
                    case Type.ARRAY -> accept(t.getElementType());
                    case Type.OBJECT -> local.add(t.getInternalName());
                    case Type.METHOD -> { for (Type a : t.getArgumentTypes()) accept(a); accept(t.getReturnType()); }
                    default -> { }
                }
            }
        };
        java.util.function.BiConsumer<String, String> member = (owner, key) -> {
            if (owner.startsWith("[")) return;
            local.add(owner);
            if (external.apply(owner)) members.computeIfAbsent(owner, k -> new HashSet<>()).add(key);
        };
        if (c.superName != null) local.add(c.superName);
        if (c.interfaces != null) local.addAll(c.interfaces);
        if ("java/lang/Record".equals(c.superName)) features.merge("record classes", 1, Integer::sum);
        if (c.permittedSubclasses != null) features.merge("sealed classes (PermittedSubclasses)", 1, Integer::sum);
        if (c.nestHostClass != null || c.nestMembers != null) features.merge("nestmate attributes (classes)", 1, Integer::sum);
        if ((c.version & 0xFFFF) > 52) features.merge("classes above version 52", 1, Integer::sum);
        if (c.invisibleAnnotations != null) for (AnnotationNode a : c.invisibleAnnotations) {
            if (a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;")) {
                Set<String> t = mixins.computeIfAbsent(c.name, k -> new HashSet<>());
                for (int i = 0; a.values != null && i < a.values.size(); i += 2) {
                    Object v = a.values.get(i + 1);
                    if (v instanceof List<?> l) for (Object o : l) {
                        if (o instanceof Type ty) t.add(ty.getInternalName());
                        else if (o instanceof String s) t.add(s.replace('.', '/'));
                    }
                }
            }
        }
        for (FieldNode f : c.fields) type.accept(Type.getType(f.desc));
        for (MethodNode m : c.methods) {
            type.accept(Type.getMethodType(m.desc));
            if (m.instructions == null) continue;
            for (var insn : m.instructions) {
                if (insn instanceof MethodInsnNode mi) {
                    member.accept(mi.owner, mi.name + mi.desc);
                    type.accept(Type.getMethodType(mi.desc));
                    if (mi.itf && mi.getOpcode() != Opcodes.INVOKEINTERFACE) features.merge("interface static/private calls (ok on 8 for static)", 1, Integer::sum);
                    if (mi.owner.equals("java/lang/invoke/VarHandle")) features.merge("VarHandle calls", 1, Integer::sum);
                } else if (insn instanceof FieldInsnNode fi) {
                    member.accept(fi.owner, fi.name + ":" + fi.desc);
                    type.accept(Type.getType(fi.desc));
                } else if (insn instanceof TypeInsnNode ti) {
                    type.accept(Type.getObjectType(ti.desc));
                } else if (insn instanceof MultiANewArrayInsnNode ma) {
                    type.accept(Type.getType(ma.desc));
                } else if (insn instanceof LdcInsnNode ld) {
                    if (ld.cst instanceof Type t) type.accept(t);
                    if (ld.cst instanceof org.objectweb.asm.ConstantDynamic) features.merge("condy (ConstantDynamic)", 1, Integer::sum);
                } else if (insn instanceof InvokeDynamicInsnNode id) {
                    type.accept(Type.getMethodType(id.desc));
                    Handle b = id.bsm;
                    String k = switch (b.getOwner()) {
                        case "java/lang/invoke/LambdaMetafactory" -> null; // fine on Java 8
                        case "java/lang/invoke/StringConcatFactory" -> "indy string concatenation";
                        case "java/lang/runtime/ObjectMethods" -> "indy record ObjectMethods";
                        case "java/lang/runtime/SwitchBootstraps" -> "indy SwitchBootstraps (pattern/enum switch)";
                        default -> "other indy bootstrap " + b.getOwner();
                    };
                    if (k != null) features.merge(k, 1, Integer::sum);
                    for (Object a : id.bsmArgs) if (a instanceof Handle h) member.accept(h.getOwner(),
                            h.getTag() <= Opcodes.H_PUTSTATIC ? h.getName() + ":" + h.getDesc() : h.getName() + h.getDesc());
                }
            }
        }
        for (String r : local) if (external.apply(r) && !r.startsWith("[")) classes.add(r);
    }
}
