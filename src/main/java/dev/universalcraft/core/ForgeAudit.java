package dev.universalcraft.core;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Developer tool: proves the SRG remap against the game a Forge mod was built for, and lists the Forge API it uses.
 * It needs Forge's own jars and source patches, which are only read, never shipped.
 */
public final class ForgeAudit {
    /** What Forge's patches add to one vanilla class. */
    private static final class Patch {
        final Set<String> types = new TreeSet<>();
        /** "name/argument count", or the bare name of a field. */
        final Set<String> members = new HashSet<>();
    }

    private static final class Use {
        final Map<String, Integer> byJar = new TreeMap<>();
        final Set<String> where = new TreeSet<>();

        void add(String jar, String user) {
            byJar.merge(jar, 1, Integer::sum);
            where.add(user);
        }

        int total() {
            return byJar.values().stream().mapToInt(i -> i).sum();
        }

        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder();
            byJar.forEach((j, n) -> sb.append(sb.isEmpty() ? "" : ", ").append(j).append(' ').append(n));
            return sb.toString();
        }
    }

    private static final String[][] SYSTEMS = {
            {"Config", "net/minecraftforge/common/ForgeConfigSpec|net/minecraftforge/fml/config|net/minecraftforge/fml/event/config|com/electronwill/"},
            {"Mod loading and environment", "net/minecraftforge/fml/|net/minecraftforge/api/|net/minecraftforge/forgespi/|net/minecraftforge/common/MinecraftForge|net/minecraftforge/server/ServerLifecycleHooks|net/minecraftforge/versions/|net/minecraftforge/client/loading/"},
            {"Capabilities", "net/minecraftforge/common/capabilities/|net/minecraftforge/common/util/(LazyOptional|NonNull|INBTSerializable)|net/minecraftforge/event/AttachCapabilities|net/minecraftforge/energy/"},
            {"Item handlers", "net/minecraftforge/items/"},
            {"Fluids", "net/minecraftforge/fluids/|net/minecraftforge/common/SoundAction|net/minecraftforge/client/extensions/common/IClientFluid"},
            {"Networking", "net/minecraftforge/network/"},
            {"Conditions, recipes, loot modifiers, tags, data generation", "net/minecraftforge/common/(crafting|loot|conditions|data|Tags)|net/minecraftforge/data/"},
            {"World generation", "net/minecraftforge/common/world/"},
            {"Models and client rendering", "net/minecraftforge/client/"},
            {"Registries", "net/minecraftforge/registries/"},
            {"Event bus", "net/minecraftforge/eventbus/"},
            {"Game events", "net/minecraftforge/event/"},
            {"Common helpers", "net/minecraftforge/"},
            {"Other libraries Forge bundles", "cpw/mods/|org/apache/maven/|net/jodah/"},
    };

    private final Map<String, Patch> patches = new HashMap<>();
    private final Map<String, String> toNamed = new HashMap<>();
    private final StringBuilder log = new StringBuilder();
    private Universe linked;
    private Game game;
    /** Optional: the game with Forge's patches applied, which settles every question the source patches leave open. */
    private Map<String, ClassInfo> patchedGame;
    private Universe patched;

    public static void run(Path cache, String version, Path ref, Path out, List<Path> jars) throws IOException {
        new ForgeAudit().audit(cache, version, ref, out, jars);
    }

    private void audit(Path cache, String version, Path ref, Path out, List<Path> jars) throws IOException {
        game = new Game(version, cache);
        Game.Mojang srg = game.srg();
        srg.toIntermediary().classes.forEach((named, inter) -> toNamed.put(inter, named));
        SrgRemapper ids = new SrgRemapper(srg.toIntermediary(), new Universe(List.of()));
        readPatches(ref.resolve("x-userdev/patches"));
        // Patched lines use SRG names; the linked jars no longer do.
        patches.values().forEach(p -> List.copyOf(p.members).forEach(m -> p.members.add(ids.text(m))));

        Map<String, List<byte[]>> mods = new LinkedHashMap<>();
        Map<String, ClassInfo> modInfos = new HashMap<>(), forgeInfos = new HashMap<>();
        for (Path p : jars) mods.put(p.getFileName().toString().replaceAll("-.*", ""), classes(p, modInfos));
        List<byte[]> forge = new ArrayList<>(classes(ref.resolve("universal.jar"), forgeInfos));
        try (Stream<Path> s = Files.list(ref.resolve("lib"))) {
            for (Path p : s.sorted().toList()) forge.addAll(classes(p, forgeInfos));
        }
        SrgRemapper remapper = new SrgRemapper(srg.toIntermediary(), new Universe(List.of(modInfos, srg.classes(), forgeInfos)));
        mods.replaceAll((k, v) -> remap(v, remapper));
        List<byte[]> forgeOut = remap(forge, remapper);
        linked = new Universe(List.of(infos(mods.values().stream().flatMap(List::stream).toList()), game.classes, infos(forgeOut)));

        line("Forge " + version + " remap check. SRG ids with several intermediary names: " + remapper.ambiguous.size()
                + "; SRG names nothing was found for: " + remapper.unknown + "; mapped by id alone: " + remapper.fallbacks);
        Path patchedJar = ref.resolve("patched-srg.jar");
        if (Files.exists(patchedJar)) {
            Map<String, ClassInfo> infos = new HashMap<>();
            for (byte[] b : remap(classes(patchedJar, new HashMap<>()), remapper)) {
                ClassInfo c = ClassInfo.read(b);
                infos.put(c.name, c);
            }
            patchedGame = infos;
            patched = new Universe(List.of(infos(mods.values().stream().flatMap(List::stream).toList()), infos, infos(forgeOut)));
        }
        for (var e : mods.entrySet()) links(e.getKey(), e.getValue());
        links("(Forge itself)", forgeOut);
        Files.writeString(out.resolve("INVENTORY.md"), inventory(mods, version));
        Files.writeString(out.resolve("remap-check.txt"), log);
        Files.writeString(out.resolve("forge-extensions.txt"), extensions());
        log.toString().lines().filter(l -> !l.startsWith("    ")).forEach(System.out::println);
    }

    private void line(String s) {
        log.append(s).append('\n');
    }

    // ---- inputs ----

    private static List<byte[]> classes(Path jar, Map<String, ClassInfo> into) throws IOException {
        List<byte[]> out = new ArrayList<>();
        for (var e : Game.unzip(Files.readAllBytes(jar)).entrySet()) {
            if (!Converter.isClass(e.getKey())) continue;
            out.add(e.getValue());
            ClassInfo c = ClassInfo.read(e.getValue());
            into.putIfAbsent(c.name, c);
        }
        return out;
    }

    private static List<byte[]> remap(List<byte[]> in, Remapper remapper) {
        List<byte[]> out = new ArrayList<>();
        for (byte[] b : in) {
            ClassWriter w = new ClassWriter(0);
            new ClassReader(b).accept(new ClassRemapper(w, remapper), 0);
            out.add(w.toByteArray());
        }
        return out;
    }

    private static Map<String, ClassInfo> infos(List<byte[]> classes) {
        Map<String, ClassInfo> out = new HashMap<>();
        for (byte[] b : classes) {
            ClassInfo c = ClassInfo.read(b);
            out.putIfAbsent(c.name, c);
        }
        return out;
    }

    private static final Pattern FORGE_TYPE = Pattern.compile("net\\.minecraftforge\\.[\\w.]+");
    private static final Pattern TYPE_DECL = Pattern.compile("^\\s*(?:(?:public|protected|private|static|abstract|final|sealed|non-sealed)\\s+)*(?:class|interface|enum|record)\\s+(\\w+)");
    private static final Pattern FIELD_DECL = Pattern.compile("^\\s*(?:(?:public|protected|private|static|final|volatile|transient)\\s+)+[\\w.$<>\\[\\],? ]+\\s(\\w+)\\s*[=;].*");
    /** Everything before the parameter list, split off by hand because generics make one expression too slow. */
    private static final Pattern METHOD_HEAD = Pattern.compile("^\\s*(?:@[\\w.]+(?:\\([^)]*\\))?\\s+)*(?:(?:public|protected|private|static|final|abstract|default|synchronized)\\s+)*(?:[\\w.$<>\\[\\],?@& ]+\\s)?(\\w+)$");

    /** Reads which types and members the source patches add. Text only, so descriptors are not known. */
    private void readPatches(Path dir) throws IOException {
        List<Path> files;
        try (Stream<Path> s = Files.walk(dir)) {
            files = s.filter(p -> p.toString().endsWith(".java.patch")).toList();
        }
        for (Path p : files) {
            String top = dir.relativize(p).toString().replace('\\', '/').replace(".java.patch", "");
            String topSimple = top.substring(top.lastIndexOf('/') + 1);
            Patch outer = patches.computeIfAbsent(top, k -> new Patch());
            Patch current = outer;
            String simple = topSimple;
            for (String l : Files.readAllLines(p)) {
                if (l.isEmpty() || l.startsWith("+++") || l.startsWith("---")) continue;
                if (l.startsWith("@@")) {
                    // Hunk headers do not name the class, so nested members are also noted on the outer one.
                    current = outer;
                    simple = topSimple;
                    continue;
                }
                boolean added = l.charAt(0) == '+';
                String code = l.substring(1);
                Matcher t = TYPE_DECL.matcher(code);
                if (t.find()) {
                    simple = t.group(1);
                    current = simple.equals(topSimple) ? outer : patches.computeIfAbsent(nested(top, simple), k -> new Patch());
                    Matcher f = FORGE_TYPE.matcher(code);
                    while (added && f.find()) current.types.add(f.group().replace('.', '/'));
                    if (added && code.contains("record " + simple + "(")) {
                        String header = code.substring(code.indexOf('(') + 1, code.indexOf(')', code.indexOf('(')));
                        current.members.add("<init>/" + argc(header));
                        for (String part : header.split(",")) current.members.add(part.strip().replaceAll(".*\\s", "") + "/0");
                    }
                    continue;
                }
                if (!added) continue;
                String name = declared(code, simple);
                if (name == null) continue;
                current.members.add(name);
                outer.members.add(name);
            }
        }
    }

    /** The member a source line declares, or null. */
    private static String declared(String code, String simpleClass) {
        String s = code.replaceAll("//.*", "").strip();
        if (s.matches("(?:return|new|else|throw|if|for|while|super|this|case)\\b.*")) return null;
        Matcher f = FIELD_DECL.matcher(s);
        if (f.matches()) return f.group(1);
        // Skip annotations' own parentheses.
        int open = s.indexOf('(');
        while (open > 0 && s.substring(0, open).matches("(?:.*\\s)?@[\\w.]+")) open = s.indexOf('(', s.indexOf(')', open));
        if (open <= 0 || !(s.endsWith("{") || s.endsWith("}") || s.endsWith(";"))) return null;
        String before = s.substring(0, open);
        Matcher h = METHOD_HEAD.matcher(before);
        if (!h.matches() || before.contains("=")) return null;
        boolean ctor = h.group(1).equals(simpleClass);
        if (!ctor && !before.strip().contains(" ")) return null; // a plain call
        int depth = 0, close = -1;
        for (int i = open; i < s.length(); i++) {
            if (s.charAt(i) == '(') depth++;
            else if (s.charAt(i) == ')' && --depth == 0) {
                close = i;
                break;
            }
        }
        if (close < 0) return null;
        return (ctor ? "<init>" : h.group(1)) + "/" + argc(s.substring(open + 1, close));
    }

    private String nested(String top, String simple) {
        String direct = top + "$" + simple;
        if (toNamed.containsValue(direct)) return direct;
        return toNamed.values().stream().filter(c -> c.startsWith(top + "$") && c.endsWith("$" + simple)).findFirst().orElse(direct);
    }

    private static int argc(String args) {
        if (args.isBlank()) return 0;
        int depth = 0, n = 1;
        for (char c : args.toCharArray()) {
            if (c == '<' || c == '(') depth++;
            else if (c == '>' || c == ')') depth--;
            else if (c == ',' && depth == 0) n++;
        }
        return n;
    }

    // ---- remap check ----

    private interface Refs {
        void member(String owner, String name, String desc, boolean method, String where);
    }

    private static void refs(ClassNode node, Refs out) {
        for (MethodNode m : node.methods) {
            String where = node.name + "." + m.name;
            for (AbstractInsnNode insn : m.instructions) {
                if (insn instanceof MethodInsnNode i) out.member(i.owner, i.name, i.desc, true, where);
                else if (insn instanceof FieldInsnNode i) out.member(i.owner, i.name, i.desc, false, where);
                else if (insn instanceof InvokeDynamicInsnNode i) {
                    for (Object arg : i.bsmArgs) {
                        if (arg instanceof Handle h) out.member(h.getOwner(), h.getName(), h.getDesc(), h.getTag() > Opcodes.H_PUTSTATIC, where);
                    }
                }
            }
        }
    }

    private static String key(String name, String desc, boolean method) {
        return method ? name + desc : name + ":" + desc;
    }

    private Universe.Found find(String owner, String name, String desc, boolean method) {
        return method ? linked.method(owner, name + desc) : linked.field(owner, name + ":" + desc);
    }

    private boolean isGame(String c) {
        return game.classes.containsKey(c) || c.startsWith("net/minecraft/");
    }

    /** Where Forge adds a member to {@code owner} or its ancestors: an extension interface, a patch, or null. */
    private String origin(String owner, String name, String desc, boolean method) {
        List<String> ancestors = name.equals("<init>") ? List.of(owner) : linked.ancestors(owner);
        for (String a : ancestors) {
            Patch p = patches.get(toNamed.getOrDefault(a, a));
            if (p == null || name.equals("<init>")) continue;
            for (String type : p.types) {
                Universe.Found f = find(type, name, desc, method);
                if (f.member() != null) return f.member().owner().name;
            }
        }
        String id = method ? name + "/" + Type.getArgumentCount(desc) : name;
        for (String a : ancestors) {
            Patch p = patches.get(toNamed.getOrDefault(a, a));
            if (p != null && p.members.contains(id)) return "patch of " + toNamed.getOrDefault(a, a);
            // A hunk inside a nested class does not name it, so what it adds was noted on the outer class.
            String named = toNamed.getOrDefault(a, a);
            Patch outer = named.contains("$") ? patches.get(named.substring(0, named.indexOf('$'))) : null;
            if (outer != null && outer.members.contains(id)) return "patch of " + named;
        }
        return null;
    }

    private void links(String jar, List<byte[]> classes) {
        int[] n = new int[4];
        Map<String, Use> added = new TreeMap<>(), wrong = new TreeMap<>(), open = new TreeMap<>();
        Set<String> notInForge = new TreeSet<>(), missingClasses = new TreeSet<>(), leftovers = new TreeSet<>();
        for (byte[] bytes : classes) {
            Matcher srg = SrgRemapper.MEMBER.matcher(new String(bytes, StandardCharsets.ISO_8859_1));
            while (srg.find()) leftovers.add(srg.group());
            ClassNode node = new ClassNode();
            new ClassReader(bytes).accept(node, ClassReader.SKIP_FRAMES);
            node.accept(new ClassRemapper(new ClassNode(), new Remapper() {
                @Override
                public String map(String name) {
                    if (name.startsWith("net/minecraft/")) {
                        n[0]++;
                        if (linked.get(name) == null) missingClasses.add(name + " in " + node.name);
                    }
                    return null;
                }
            }));
            refs(node, (owner, name, desc, method, where) -> {
                if (owner.startsWith("[") || linked.ancestors(owner).stream().noneMatch(this::isGame)) return;
                n[1]++;
                Universe.Found f = find(owner, name, desc, method);
                if (patched != null && (method ? patched.method(owner, name + desc) : patched.field(owner, name + ":" + desc)).member() == null) {
                    notInForge.add(named(owner) + "." + key(name, named(desc), method));
                }
                if (f.member() != null) return;
                String origin = origin(owner, name, desc, method);
                String id = named(owner) + "." + key(name, named(desc), method);
                (origin != null ? added : f.complete() ? wrong : open)
                        .computeIfAbsent(id + (origin == null ? "" : "   <- " + origin), k -> new Use()).add(jar, where);
                n[origin != null ? 2 : 3]++;
            });
        }
        line("== " + jar + ": " + n[0] + " net/minecraft class mentions, " + n[1] + " member references on game classes; "
                + n[2] + " references (" + added.size() + " members) are to members Forge adds, " + n[3] + " (" + (wrong.size() + open.size())
                + " members) unexplained; SRG names left over: " + leftovers.size() + "; classes missing: " + missingClasses.size());
        if (patched != null) line("  against the Forge-patched game: " + notInForge.size() + " members do not resolve");
        section("not in the Forge-patched game", notInForge.stream());
        section("SRG names left in the output", leftovers.stream());
        section("game classes that do not exist", missingClasses.stream());
        section("UNEXPLAINED: not in the game, and no Forge patch found", wrong.entrySet().stream().map(ForgeAudit::example));
        section("UNRESOLVED: part of the hierarchy is not available", open.entrySet().stream().map(ForgeAudit::example));
        section("vanilla names among those Forge changed (a wrong remap would show up here)",
                added.keySet().stream().filter(k -> k.matches(".*\\.(?:method|field|comp)_\\d+.*")));
        if (!jar.startsWith("(")) {
            section("members Forge patched in", added.entrySet().stream().sorted(byUse()).map(e -> e.getValue().total() + "x " + e.getKey()));
        }
    }

    private static String example(Map.Entry<String, Use> e) {
        return e.getKey() + "   " + e.getValue().total() + "x, e.g. " + e.getValue().where.iterator().next();
    }

    private void section(String title, Stream<String> lines) {
        List<String> l = lines.toList();
        if (l.isEmpty()) return;
        line("  -- " + title + " (" + l.size() + ")");
        l.forEach(s -> line("    " + s));
    }

    private static final Pattern GAME_CLASS = Pattern.compile("net/minecraft/[\\w/$]+");

    private String named(String s) {
        return GAME_CLASS.matcher(s).replaceAll(m -> Matcher.quoteReplacement(toNamed.getOrDefault(m.group(), m.group())));
    }

    private static Comparator<Map.Entry<String, Use>> byUse() {
        return Comparator.<Map.Entry<String, Use>>comparingInt(e -> -e.getValue().total()).thenComparing(Map.Entry::getKey);
    }

    // ---- inventory ----

    private static final List<Pattern> SYSTEM_PATTERNS = Stream.of(SYSTEMS).map(s -> Pattern.compile("^(?:" + s[1] + ")")).toList();

    private static int system(String c) {
        for (int i = 0; i < SYSTEMS.length; i++) if (SYSTEM_PATTERNS.get(i).matcher(c).find()) return i;
        return -1;
    }

    private String inventory(Map<String, List<byte[]>> mods, String version) {
        Map<String, Use> classUse = new TreeMap<>(), events = new TreeMap<>(), calls = new TreeMap<>(), overrides = new TreeMap<>();
        Map<String, Map<String, Use>> members = new TreeMap<>(), implemented = new TreeMap<>();
        mods.forEach((jar, list) -> {
            for (byte[] bytes : list) {
                ClassNode node = new ClassNode();
                new ClassReader(bytes).accept(node, ClassReader.SKIP_FRAMES);
                Set<String> seen = new HashSet<>();
                node.accept(new ClassRemapper(new ClassNode(), new Remapper() {
                    @Override
                    public String map(String name) {
                        if (system(name) >= 0 && seen.add(name)) classUse.computeIfAbsent(name, k -> new Use()).add(jar, node.name);
                        return null;
                    }
                }));
                refs(node, (owner, name, desc, method, where) -> {
                    if (owner.startsWith("[")) return;
                    Universe.Found f = find(owner, name, desc, method);
                    if (f.member() != null) {
                        String declared = f.member().owner().name;
                        if (system(declared) >= 0) {
                            String label = (f.member().is(Opcodes.ACC_STATIC) ? "static " : "") + key(name, named(desc), method);
                            members.computeIfAbsent(declared, k -> new TreeMap<>()).computeIfAbsent(label, k -> new Use()).add(jar, where);
                        }
                    } else if (linked.ancestors(owner).stream().anyMatch(this::isGame)) {
                        String origin = origin(owner, name, desc, method);
                        if (origin != null) calls.computeIfAbsent(patchLabel(owner, origin) + "." + key(name, named(desc), method), k -> new Use()).add(jar, where);
                    }
                });
                boolean game = linked.ancestors(node.name).stream().skip(1).anyMatch(this::isGame);
                for (MethodNode m : node.methods) {
                    events(m, e -> events.computeIfAbsent(e, k -> new Use()).add(jar, node.name));
                    if (m.name.startsWith("<") || (m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE | Opcodes.ACC_SYNTHETIC)) != 0) continue;
                    Universe.Found f = linked.inherited(node.name, m.name + m.desc);
                    if (f.member() != null) {
                        String declared = f.member().owner().name;
                        if (system(declared) >= 0) implemented.computeIfAbsent(declared, k -> new TreeMap<>())
                                .computeIfAbsent(named(m.name + m.desc), k -> new Use()).add(jar, node.name);
                    } else if (game) {
                        String origin = inheritedOrigin(node.name, m.name, m.desc);
                        if (origin != null) overrides.computeIfAbsent(patchLabel(node.name, origin) + "." + m.name + named(m.desc), k -> new Use()).add(jar, node.name);
                    }
                }
            }
        });

        StringBuilder sb = new StringBuilder("# Forge " + version + " API used by " + String.join(" and ", mods.keySet()) + "\n\n"
                + "Generated by `Dev forge-audit` from the remapped jars, resolved against Minecraft " + version + ", Forge's own jars and its source patches.\n"
                + "For a class, the numbers are how many mod classes mention it. For a member, how many instructions or method references use it,\n"
                + "counted under the class that declares it. *Implements* are mod methods that override or implement a Forge API method; the layer must call them.\n\n");
        sb.append("## Summary\n\n| System | Classes | Members used | Uses | Members implemented |\n|---|---|---|---|---|\n");
        for (int s = 0; s < SYSTEMS.length; s++) {
            int sys = s;
            List<Map<String, Use>> used = members.entrySet().stream().filter(e -> system(e.getKey()) == sys).map(Map.Entry::getValue).toList();
            sb.append("| ").append(SYSTEMS[s][0]).append(" | ").append(classUse.keySet().stream().filter(c -> system(c) == sys).count())
                    .append(" | ").append(used.stream().mapToInt(Map::size).sum())
                    .append(" | ").append(used.stream().flatMap(m -> m.values().stream()).mapToInt(Use::total).sum())
                    .append(" | ").append(implemented.entrySet().stream().filter(e -> system(e.getKey()) == sys).mapToInt(e -> e.getValue().size()).sum()).append(" |\n");
        }
        sb.append("| Members Forge adds to vanilla classes | - | ").append(calls.size()).append(" | ")
                .append(calls.values().stream().mapToInt(Use::total).sum()).append(" | ").append(overrides.size()).append(" |\n\n");

        sb.append(coverage(classUse, members));
        sb.append("## Vanilla classes: members added by Forge that the mods use\n\n");
        table(sb, "Member", calls);
        sb.append("## Vanilla classes: Forge-only methods the mods override\n\nForge's patched game calls these. Fabric's never will, unless the layer does.\n\n");
        table(sb, "Method", overrides);
        sb.append("## Events listened for\n\nFrom `@SubscribeEvent` methods and typed lambda listeners.\n\n");
        table(sb, "Event", events);
        for (int s = 0; s < SYSTEMS.length; s++) {
            int sys = s;
            sb.append("## ").append(SYSTEMS[s][0]).append("\n\n");
            Set<String> names = new TreeSet<>();
            for (Map<String, ?> m : List.<Map<String, ?>>of(classUse, members, implemented)) {
                m.keySet().stream().filter(c -> system(c) == sys).forEach(names::add);
            }
            names.stream().sorted(Comparator.comparingInt((String c) -> -score(c, classUse, members)).thenComparing(c -> c)).forEach(c -> {
                Use u = classUse.get(c);
                sb.append("- **").append(c).append("** (").append(u == null ? "only through subclasses" : u).append(")\n");
                members.getOrDefault(c, Map.of()).entrySet().stream().sorted(byUse())
                        .forEach(e -> sb.append("  - `").append(e.getKey()).append("` ").append(e.getValue()).append('\n'));
                implemented.getOrDefault(c, Map.of()).entrySet().stream().sorted(byUse())
                        .forEach(e -> sb.append("  - implements `").append(e.getKey()).append("` ").append(e.getValue()).append('\n'));
            });
            sb.append('\n');
        }
        return sb.toString();
    }

    /** How much of what the mods use UniversalCraft's own layer already has. */
    private String coverage(Map<String, Use> classUse, Map<String, Map<String, Use>> members) {
        Universe layer = new Universe(List.of());
        int[][] n = new int[SYSTEMS.length][4];
        List<String> missing = new ArrayList<>();
        classUse.keySet().forEach(c -> {
            n[system(c)][0]++;
            if (layer.get(c) != null) n[system(c)][1]++;
        });
        members.forEach((c, m) -> m.keySet().forEach(label -> {
            String key = label.replace("static ", "");
            boolean method = key.contains("(");
            // The inventory shows Mojang's names; the layer in this jar uses intermediary ones.
            Matcher t = GAME_CLASS.matcher(key);
            String inter = t.replaceAll(r -> Matcher.quoteReplacement(fromNamed(r.group())));
            n[system(c)][2]++;
            boolean there = layer.get(c) != null && (method ? layer.method(c, inter) : layer.field(c, inter)).member() != null;
            if (there) n[system(c)][3]++;
            else if (layer.get(c) != null) missing.add(c + "." + key);
        }));
        StringBuilder sb = new StringBuilder("## What UniversalCraft's layer has so far\n\n| System | Classes | Members |\n|---|---|---|\n");
        for (int s = 0; s < n.length; s++) {
            if (n[s][0] > 0) sb.append("| ").append(SYSTEMS[s][0]).append(" | ").append(n[s][1]).append(" of ").append(n[s][0]).append(" | ")
                    .append(n[s][3]).append(" of ").append(n[s][2]).append(" |\n");
        }
        sb.append("\nUsed members still missing from classes the layer has:\n\n");
        missing.stream().sorted().forEach(m -> sb.append("- `").append(m).append("`\n"));
        // The layer must not offer anything real Forge does not, or a wrong signature would go unnoticed.
        List<String> extra = new ArrayList<>();
        for (String c : layerClasses()) {
            ClassInfo ours = layer.get(c), real = linked.get(c);
            if (real == null) {
                extra.add(c);
                continue;
            }
            ours.methods.forEach((k, acc) -> {
                if ((acc & Opcodes.ACC_PUBLIC) != 0 && (acc & Opcodes.ACC_SYNTHETIC) == 0 && linked.method(c, k).member() == null) extra.add(c + "." + named(k));
            });
            ours.fields.forEach((k, acc) -> {
                if ((acc & Opcodes.ACC_PUBLIC) != 0 && linked.field(c, k).member() == null) extra.add(c + "." + named(k));
            });
        }
        line("Layer: " + layerClasses().size() + " net/minecraftforge classes; public parts real Forge does not have:");
        extra.stream().sorted().forEach(e -> line("    " + e));
        return sb.append('\n').toString();
    }

    private String fromNamed(String named) {
        return toNamed.entrySet().stream().filter(e -> e.getValue().equals(named)).map(Map.Entry::getKey).findFirst().orElse(named);
    }

    /** The net/minecraftforge classes bundled in the jar this runs from. */
    private static List<String> layerClasses() {
        try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(Path.of(ForgeAudit.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toFile())) {
            return zip.stream().map(java.util.zip.ZipEntry::getName).filter(e -> e.startsWith("net/minecraftforge/") && e.endsWith(".class"))
                    .map(e -> e.substring(0, e.length() - 6)).toList();
        } catch (IOException | java.net.URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    private void events(MethodNode m, java.util.function.Consumer<String> out) {
        for (var a : Verifier.annotations(m)) {
            if (a.desc.equals("Lnet/minecraftforge/eventbus/api/SubscribeEvent;")) out.accept(Type.getArgumentTypes(m.desc)[0].getInternalName());
        }
        for (AbstractInsnNode insn : m.instructions) {
            if (!(insn instanceof InvokeDynamicInsnNode i) || !i.desc.endsWith(")Ljava/util/function/Consumer;") || i.bsmArgs.length < 3
                    || !(i.bsmArgs[2] instanceof Type t) || t.getSort() != Type.METHOD || t.getArgumentCount() != 1) continue;
            Type arg = t.getArgumentTypes()[0];
            if (arg.getSort() == Type.OBJECT && linked.ancestors(arg.getInternalName()).contains("net/minecraftforge/eventbus/api/Event")) {
                out.accept(arg.getInternalName());
            }
        }
    }

    private static int score(String c, Map<String, Use> classUse, Map<String, Map<String, Use>> members) {
        return (classUse.containsKey(c) ? classUse.get(c).total() : 0)
                + members.getOrDefault(c, Map.of()).values().stream().mapToInt(Use::total).sum();
    }

    private String inheritedOrigin(String name, String method, String desc) {
        ClassInfo info = linked.get(name);
        List<String> parents = new ArrayList<>(info.interfaces);
        if (info.superName != null) parents.add(0, info.superName);
        for (String p : parents) {
            String o = origin(p, method, desc, true);
            if (o != null) return o;
        }
        return null;
    }

    /** The vanilla class that gained the member, with the extension interface that declares it. */
    private String patchLabel(String owner, String origin) {
        if (origin.startsWith("patch of ")) return origin.substring(9);
        for (String a : linked.ancestors(owner)) {
            Patch p = patches.get(toNamed.getOrDefault(a, a));
            if (p == null) continue;
            for (String t : p.types) {
                if (linked.ancestors(t).contains(origin)) {
                    return toNamed.getOrDefault(a, a) + " [" + origin.substring(origin.lastIndexOf('/') + 1) + "]";
                }
            }
        }
        return origin;
    }

    private static void table(StringBuilder sb, String title, Map<String, Use> uses) {
        sb.append("| Uses | ").append(title).append(" | By |\n|---|---|---|\n");
        uses.entrySet().stream().sorted(byUse()).forEach(e -> sb.append("| ").append(e.getValue().total()).append(" | `")
                .append(e.getKey()).append("` | ").append(e.getValue()).append(" |\n"));
        sb.append('\n');
    }

    /**
     * Hooks Forge adds to vanilla classes, in Forge's names: "class name(desc)" for extension interfaces and
     * "class name/argument count" for methods patched in directly.
     */
    private String extensions() {
        Set<String> out = new TreeSet<>();
        patches.forEach((owner, p) -> {
            for (String type : p.types) {
                if (linked.get(type) == null) continue;
                for (String a : linked.ancestors(type)) {
                    if (isGame(a) || linked.get(a) == null || a.startsWith("java/")) continue;
                    linked.get(a).methods.forEach((key, acc) -> {
                        if ((acc & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE | Opcodes.ACC_SYNTHETIC)) == 0 && !key.startsWith("<")) out.add(owner + " " + named(key));
                    });
                }
            }
            if (patchedGame != null) return;
            for (String m : p.members) if (m.contains("/") && !m.matches("(?:<|[mf]_\\d+_|(?:method|field|comp)_\\d+).*")) out.add(owner + " " + m);
        });
        if (patchedGame != null) game.classes.values().forEach(c -> {
            ClassInfo p = patchedGame.get(c.name);
            if (p != null) p.methods.forEach((key, acc) -> {
                if (!c.methods.containsKey(key) && (acc & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE | Opcodes.ACC_SYNTHETIC)) == 0
                        && !key.matches("(?:<|(?:method|field|comp)_\\d+).*") && linked.inherited(c.name, key).member() == null) out.add(toNamed.getOrDefault(c.name, c.name) + " " + named(key));
            });
        });
        return String.join("\n", out) + "\n";
    }
}
