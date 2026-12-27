package dev.universalcraft.core;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Collectors;

/** Prints detected class renames and, for versions that both have intermediary names, scores them against those. */
public final class RenameCheck {
    public static void main(String[] args) throws IOException {
        if (args[2].equals("library")) {
            library(Path.of(args[1]), args[3], args[4], Path.of(args[5]), Path.of(args[6]), java.nio.file.Files.readAllLines(Path.of(args[7])));
            return;
        }
        if (args[2].equals("measure")) {
            measure(Path.of(args[1]), args[3], args[4], java.util.List.of(args).subList(5, args.length));
            return;
        }
        Game a = new Game(args[2], Path.of(args[1])), b = new Game(args[3], Path.of(args[1]));
        Map<String, String> truth = new HashMap<>(), back = new HashMap<>();
        if (!a.named && !b.named) {
            b.mojang().toIntermediary().classes.forEach((named, id) -> back.put(id, named));
            a.mojang().toIntermediary().classes.forEach((named, id) -> {
                String now = back.get(id);
                if (now != null && !now.equals(named) && id.contains("class_")
                        && !named.matches(".*\\$\\d+\\w*|.*package-info")) truth.put(named, now);
            });
        }
        if (args.length > 4 && args[4].equals("members")) {
            members(a, b);
            return;
        }
        if (args.length > 4) {
            Map<String, String> all = Renames.classes(a, new Game(args[4], Path.of(args[1])), b);
            all.forEach((x, y) -> System.out.println(x + "\t" + y));
            System.out.println(all.size() + " renames via " + args[4]);
            return;
        }
        int right = 0, wrong = 0, unknown = 0;
        Map<String, Renames.Match> found = Renames.classes(a, b);
        for (var e : found.entrySet()) {
            String t = truth.get(e.getKey());
            String verdict = t == null ? "?" : t.equals(e.getValue().to()) ? "ok" : "WRONG(" + t + ")";
            if (t == null) unknown++;
            else if (verdict.equals("ok")) right++;
            else wrong++;
            System.out.printf(java.util.Locale.ROOT, "%s\t%.2f\t%.1f\t%s\t%s%n", verdict, e.getValue().score(), e.getValue().lead(), e.getKey(), e.getValue().to());
        }
        for (String t : new TreeSet<>(truth.keySet())) {
            if (!found.containsKey(t)) System.out.println("missed\t\t\t" + t + "\t" + truth.get(t));
        }
        long gone = a.mojang().classes().keySet().stream().filter(c -> !b.mojangHas(c)).count();
        System.out.println("vanished " + gone + ", matched " + found.size() + "; intermediary agrees on " + right + ", disagrees on "
                + wrong + ", has no opinion on " + unknown + "; it knows " + truth.size() + " renames");
    }

    private static void members(Game a, Game b) throws IOException {
        Map<String, String> classes = Renames.classes(a, b).entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().to()));
        Map<String, String> idA = ids(a), idB = ids(b), backA = new HashMap<>(), backB = new HashMap<>();
        idA.forEach((k, v) -> backA.put(v, k));
        idB.forEach((k, v) -> backB.put(v, k));
        int right = 0, wrong = 0, unknown = 0;
        for (var e : MemberRenames.find(a, b, classes).entrySet()) {
            String x = idA.get(e.getKey()), y = idB.get(e.getValue());
            String verdict = a.named || b.named || !backB.containsKey(x) && !backA.containsKey(y) ? "?" : x.equals(y) ? "ok" : "WRONG";
            if (verdict.equals("?")) unknown++;
            else if (verdict.equals("ok")) right++;
            else wrong++;
            System.out.println(verdict + "\t" + e.getKey() + "\t" + e.getValue() + (verdict.equals("WRONG") ? "\t" + backB.get(x) + "\t" + backA.get(y) : ""));
        }
        System.out.println("members: intermediary agrees on " + right + ", disagrees on " + wrong + ", has no opinion on " + unknown);
    }

    private static Map<String, String> ids(Game g) throws IOException {
        Map<String, String> out = new HashMap<>();
        Names n = g.mojang().toIntermediary();
        for (var table : java.util.List.of(n.methods, n.fields)) {
            table.forEach((owner, m) -> m.forEach((key, id) -> out.put(owner + "." + key, id)));
        }
        return out;
    }

    /**
     * How many distinct parts of game {@code a} that real mods use are missing from {@code b} under their old name,
     * and how many of those are found again by following renames. Folders are named loader-version.
     */
    private static void measure(Path cache, String a, String b, java.util.List<String> folders) throws IOException {
        Map<String, Game> games = new HashMap<>();
        Bridge.Games get = v -> {
            Game g = games.get(v);
            if (g == null) games.put(v, g = new Game(v, cache));
            return g;
        };
        Game from = get.get(a), to = get.get(b);
        Universe old = new Universe(java.util.List.of(from.classes)), now = new Universe(java.util.List.of(to.classes));
        java.util.Set<String> refs = new TreeSet<>();
        for (String folder : folders) {
            String source = folder.substring(folder.lastIndexOf('-') + 1);
            Bridge bridge = new Bridge(get.get(source), from, get);
            boolean neo = Path.of(folder).getFileName().toString().startsWith("neoforge");
            var ids = neo ? get.get(source).mojang().toIntermediary().remapper(get.get(source).mojang().classes()::get) : null;
            try (var jars = java.nio.file.Files.list(Path.of(folder))) {
                for (Path jar : jars.filter(p -> p.toString().endsWith(".jar")).toList()) refs(java.nio.file.Files.readAllBytes(jar), ids, bridge, old, refs);
            }
            if (!source.equals(a)) games.remove(source);
        }
        Bridge renames = new Bridge(from, to, get);
        Map<String, String> plain = new HashMap<>();
        from.mojang().toIntermediary().classes.forEach((named, id) -> plain.put(id, named));
        Map<String, String> plainMembers = new HashMap<>();
        ids(from).forEach((k, id) -> plainMembers.putIfAbsent(id, MemberRenames.name(k)));
        var off = new org.objectweb.asm.commons.Remapper() {
            @Override
            public String map(String name) {
                return plain.getOrDefault(name, name);
            }
        };
        int[] classes = new int[4], members = new int[4];
        for (String r : refs) {
            int dot = r.indexOf('.');
            int[] count = dot < 0 ? classes : members;
            count[0]++;
            String kind;
            if (dot < 0) {
                if (to.classes.containsKey(off.map(r))) continue;
                boolean found = to.classes.containsKey(renames.map(r));
                count[found ? 1 : 3]++;
                System.out.println((found ? "class-renamed\t" : "class-gone\t") + off.map(r) + "\t" + renames.map(r));
                continue;
            }
            String owner = r.substring(0, dot), key = r.substring(dot + 1);
            boolean method = key.indexOf('(') >= 0;
            int i = key.indexOf(method ? '(' : ':');
            String name = key.substring(0, i), desc = key.substring(method ? i : i + 1), sep = method ? "" : ":";
            String same = plainMembers.getOrDefault(name, name);
            if (has(now, off.map(owner), same + sep + (method ? off.mapMethodDesc(desc) : off.mapDesc(desc)), method)) continue;
            String moved = renames.map(owner), desc2 = method ? renames.mapMethodDesc(desc) : renames.mapDesc(desc);
            String name2 = method ? renames.mapMethodName(owner, name, desc) : renames.mapFieldName(owner, name, desc);
            if (has(now, moved, name2 + sep + desc2, method)) {
                count[name2.equals(same) ? 1 : 2]++;
                kind = name2.equals(same) ? "member-of-renamed-class\t" : "member-renamed\t";
            } else {
                count[3]++;
                kind = to.classes.containsKey(moved) ? "member-changed\t" : "member-of-gone-class\t";
            }
            System.out.println(kind + off.map(owner) + "." + same + sep + (method ? off.mapMethodDesc(desc) : off.mapDesc(desc)) + "\t" + moved + "." + name2 + sep + desc2);
        }
        System.out.println("classes used " + classes[0] + ": renamed " + classes[1] + ", gone " + classes[3]);
        System.out.println("members used " + members[0] + ": same name but a class in it was renamed " + members[1] + ", itself renamed "
                + members[2] + ", changed or gone " + members[3]);
    }

    /**
     * Suggests renames between two builds of a library, such as Fabric API, made for different game versions.
     *
     * @param known pairs settled by hand: "OLDCLASS NEWCLASS" or "word OLDMEMBER NEWMEMBER"
     */
    private static void library(Path cache, String a, String b, Path oldJar, Path newJar, java.util.List<String> known) throws IOException {
        Bridge bridge = new Bridge(new Game(a, cache), new Game(b, cache), v -> new Game(v, cache));
        Map<String, org.objectweb.asm.tree.ClassNode> olds = new java.util.TreeMap<>(), news = new java.util.TreeMap<>();
        library(java.nio.file.Files.readAllBytes(oldJar), bridge, olds);
        library(java.nio.file.Files.readAllBytes(newJar), null, news);
        Map<String, java.util.Set<String>> x = new HashMap<>(), y = new HashMap<>();
        olds.forEach((n, c) -> { if (!news.containsKey(n)) x.put(n, Renames.features(c)); });
        news.forEach((n, c) -> { if (!olds.containsKey(n)) y.put(n, Renames.features(c)); });
        // Fabric API moved from Yarn's vocabulary to Mojang's, so try the usual words before comparing contents.
        Map<String, String> to = new java.util.TreeMap<>();
        Map<String, String> settled = new HashMap<>();
        for (String line : known) {
            String[] p = line.split(" ");
            if (p.length == 2 && x.containsKey(p[0]) && y.containsKey(p[1])) to.put(p[0], p[1]);
            else if (p.length == 3) settled.put(p[1], p[2]);
            else System.out.println("# no such pair: " + line);
        }
        for (String n : x.keySet()) {
            String w = words(n);
            for (String c : java.util.List.of(w, w.replace("/api/", "/api/client/"), w.replace("/v2/", "/v3/"))) if (y.containsKey(c)) to.putIfAbsent(n, c);
        }
        Renames.classes(x, y).forEach((n, m) -> to.putIfAbsent(n, m.to()));
        for (String n : x.keySet().stream().sorted().toList()) {
            if (!n.contains("package-info") && !Character.isDigit(n.charAt(n.length() - 1))) System.out.println(to.containsKey(n) ? "class " + n + " " + to.get(n) : "# gone: " + n);
        }
        var names = new org.objectweb.asm.commons.Remapper() {
            @Override
            public String map(String n) {
                return to.getOrDefault(n, n);
            }
        };
        olds.forEach((n, c) -> {
            var d = news.get(names.map(n));
            if (d == null) return;
            java.util.Set<String> had = new java.util.HashSet<>(), has = new java.util.HashSet<>();
            c.methods.stream().filter(m -> open(m.access)).forEach(m -> had.add(m.name + names.mapMethodDesc(m.desc)));
            c.fields.stream().filter(m -> open(m.access)).forEach(m -> had.add(m.name + ":" + names.mapDesc(m.desc)));
            d.methods.stream().filter(m -> open(m.access)).forEach(m -> has.add(m.name + m.desc));
            d.fields.stream().filter(m -> open(m.access)).forEach(m -> has.add(m.name + ":" + m.desc));
            for (String h : new TreeSet<>(had)) {
                if (has.contains(h) || h.startsWith("<")) continue;
                int cut = h.indexOf('(') < 0 ? h.indexOf(':') : h.indexOf('(');
                String type = h.substring(cut);
                java.util.List<String> free = has.stream().filter(o -> !had.contains(o) && o.endsWith(type) && o.length() - type.length() == o.indexOf(type.charAt(0))).map(o -> o.substring(0, o.length() - type.length())).toList();
                long rivals = had.stream().filter(o -> !has.contains(o) && o.endsWith(type) && o.length() - type.length() == o.indexOf(type.charAt(0))).count();
                String guess = settled.getOrDefault(h.substring(0, cut), memberWords(h.substring(0, cut)));
                String now = free.contains(guess) ? guess : free.size() == 1 && rivals == 1 ? free.get(0) : null;
                System.out.println((now == null ? "# gone: " : "name ") + d.name + "." + h + " " + (now == null ? free : now + (now.equals(guess) ? "" : "   # only one with this type")));
            }
        });
    }

    private static boolean open(int access) {
        return (access & (org.objectweb.asm.Opcodes.ACC_PRIVATE | org.objectweb.asm.Opcodes.ACC_SYNTHETIC)) == 0;
    }

    private static final String[][] WORDS = {{"EntityWorldChange", "EntityLevelChange"}, {"FabricCreativeInventoryScreen", "FabricCreativeModeInventoryScreen"}, {"ItemGroupEntries", "CreativeModeTabOutput"},
            {"ItemGroup", "CreativeModeTab"}, {"KeyBinding", "KeyMapping"}, {"ScreenHandlerFactory", "MenuProvider"}, {"ScreenHandler", "Menu"}, {"World", "Level"}, {"C2S", "Serverbound"}, {"S2C", "Clientbound"},
            {"TrackedData", "EntityData"}, {"Settings", "Properties"}, {"ReadView", "ValueInput"}, {"WriteView", "ValueOutput"}, {"PointOfInterest", "Poi"}, {"EntityModelLayer", "ModelLayer"},
            {"FeatureRenderer", "RenderLayer"}, {"NetworkHandler", "PacketListenerImpl"}, {"ParticleFactory", "ParticleProvider"}, {"SpecialGuiElement", "PictureInPictureRenderer"}, {"CommandQueue", "SubmitNodeCollector"}};

    private static String words(String name) {
        for (String[] w : WORDS) name = name.replace(w[0], w[1]).replace(w[0].toLowerCase(java.util.Locale.ROOT) + "/", w[1].toLowerCase(java.util.Locale.ROOT) + "/");
        return name;
    }

    private static String memberWords(String name) {
        for (String[] w : WORDS) name = name.replace(w[0], w[1]).replace(w[0].replaceAll("(?<=[a-z])(?=[A-Z])", "_").toUpperCase(java.util.Locale.ROOT), w[1].replaceAll("(?<=[a-z])(?=[A-Z])", "_").toUpperCase(java.util.Locale.ROOT));
        return name;
    }

    private static void library(byte[] jar, Bridge bridge, Map<String, org.objectweb.asm.tree.ClassNode> out) throws IOException {
        for (var e : Game.unzip(jar).entrySet()) {
            if (e.getKey().endsWith(".jar")) library(e.getValue(), bridge, out);
            if (!e.getKey().endsWith(".class") || !e.getKey().contains("/api/") || e.getKey().startsWith("META-INF/")) continue;
            var n = new org.objectweb.asm.tree.ClassNode();
            new org.objectweb.asm.ClassReader(bridge == null ? e.getValue() : bridge.apply(e.getValue())).accept(n, 0);
            out.put(n.name, n);
        }
    }

    private static boolean has(Universe u, String owner, String key, boolean method) {
        return u.get(owner) != null && (method ? u.method(owner, key) : u.field(owner, key)).member() != null;
    }

    private static void refs(byte[] jar, org.objectweb.asm.commons.Remapper ids, Bridge bridge, Universe game, java.util.Set<String> out) throws IOException {
        for (var e : Game.unzip(jar).entrySet()) {
            if (e.getKey().endsWith(".jar")) refs(e.getValue(), ids, bridge, game, out);
            if (!e.getKey().endsWith(".class") || e.getKey().startsWith("META-INF/")) continue;
            var node = new org.objectweb.asm.tree.ClassNode();
            org.objectweb.asm.ClassVisitor sink = new org.objectweb.asm.commons.ClassRemapper(node, bridge);
            if (ids != null) sink = new org.objectweb.asm.commons.ClassRemapper(sink, ids);
            new org.objectweb.asm.ClassReader(e.getValue()).accept(sink, org.objectweb.asm.ClassReader.SKIP_DEBUG | org.objectweb.asm.ClassReader.SKIP_FRAMES);
            node.accept(new org.objectweb.asm.commons.ClassRemapper(new org.objectweb.asm.tree.ClassNode(), new org.objectweb.asm.commons.Remapper() {
                @Override
                public String map(String name) {
                    if (Verifier.isGameName(name) && game.get(name) != null) out.add(name);
                    return name;
                }
            }));
            for (var m : node.methods) {
                for (var insn : m.instructions) {
                    if (insn instanceof org.objectweb.asm.tree.MethodInsnNode c) member(game, c.owner, c.name + c.desc, true, out);
                    else if (insn instanceof org.objectweb.asm.tree.FieldInsnNode f) member(game, f.owner, f.name + ":" + f.desc, false, out);
                    else if (insn instanceof org.objectweb.asm.tree.InvokeDynamicInsnNode d) {
                        for (Object arg : d.bsmArgs) {
                            if (arg instanceof org.objectweb.asm.Handle h && h.getTag() >= org.objectweb.asm.Opcodes.H_INVOKEVIRTUAL) member(game, h.getOwner(), h.getName() + h.getDesc(), true, out);
                        }
                    }
                }
            }
        }
    }

    private static void member(Universe game, String owner, String key, boolean method, java.util.Set<String> out) {
        if (!Verifier.isGameName(owner) || game.get(owner) == null) return;
        Universe.Found f = method ? game.method(owner, key) : game.field(owner, key);
        if (f.member() != null && Verifier.isGameName(f.member().owner().name)) out.add(f.member().owner().name + "." + key);
    }
}
