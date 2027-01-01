package dev.universalcraft.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Converts Forge mods. Several can be given at once, because Forge mods link against each other: they are remapped
 * with a shared class hierarchy and checked against each other's converted classes.
 */
final class ForgePath {
    /** Libraries Forge brings along. Mods may use them freely, so a missing class is a real problem. */
    private static final Pattern FORGE_LIBRARY = Pattern.compile("(?:com/electronwill/nightconfig|cpw/mods|org/apache/maven|net/jodah/typetools|net/minecraftforge)/.*");

    /** One mod jar on its way through. */
    static final class Mod {
        final String fileName;
        final Report report;
        Map<String, byte[]> files;
        Toml toml;
        String id;
        String source;
        ForgeAdapter adapter;
        AccessTransformer access;
        /** The mod that carries this one in META-INF/jarjar, or null. */
        Mod parent;
        /** Bundled libraries that do not touch the game, by the path they get in the converted jar. */
        final Map<String, byte[]> libraries = new TreeMap<>();
        /** Set when the mod could be processed at all. */
        Map<String, byte[]> out;

        Mod(String fileName, Map<String, byte[]> files) {
            this(fileName, files, new Report());
            report.title = fileName;
        }

        private Mod(String fileName, Map<String, byte[]> files, Report report) {
            this.fileName = fileName;
            this.files = files;
            this.report = report;
        }
    }

    private final Converter converter;
    /** The ids of all mods of this run, whatever version each was made for: none of them is missing. */
    private final Set<String> inRun = new TreeSet<>();

    ForgePath(Converter converter) {
        this.converter = converter;
    }

    void convert(List<Mod> roots) throws IOException {
        // Bundled mods are converted with the one that carries them, and end up inside it again.
        List<Mod> mods = new ArrayList<>(roots);
        for (int i = 0; i < mods.size(); i++) mods.addAll(unbundle(mods.get(i)));
        Map<String, List<Mod>> bySource = new TreeMap<>();
        List<Mod> described = new ArrayList<>(mods);
        described.removeIf(m -> !describe(m));
        agree(described);
        for (Mod m : described) {
            m.toml.tables("mods").forEach(t -> inRun.add(t.get("modId")));
            bySource.computeIfAbsent(m.source, k -> new ArrayList<>()).add(m);
        }
        for (var e : bySource.entrySet()) convert(e.getKey(), e.getValue());
        // Innermost first, so that a jar is complete when it goes into the one around it.
        for (int i = mods.size() - 1; i >= 0; i--) pack(mods.get(i));

        Map<String, Mod> byId = new HashMap<>();
        for (Mod m : mods) if (m.id != null) byId.put(m.id, m);
        // A mod is only as good as the mods it needs. Repeat, since the problem can travel along a chain.
        for (boolean changed = true; changed; ) {
            changed = false;
            for (Mod m : mods) {
                if (!m.report.ok() || m.toml == null) continue;
                for (Map<String, String> dep : dependencies(m)) {
                    Mod other = byId.get(dep.get("modId"));
                    if (!required(dep) || other == null || other.report.ok()) continue;
                    m.report.blockers.add("requires the mod '" + other.id + "', which could not be converted");
                    changed = true;
                }
            }
        }
    }

    /**
     * Mods that need each other, or work together when both are there, are read with the same names when their versions
     * share them: a library saying "1.20" and a mod on it saying "1.20.1" must see each other's classes, so both are
     * read as the newer one. Optional dependencies count too, since both mods are in this run.
     */
    private static void agree(List<Mod> mods) {
        Map<String, Mod> byId = new HashMap<>();
        for (Mod m : mods) m.toml.tables("mods").forEach(t -> byId.put(t.get("modId"), m));
        for (boolean changed = true; changed; ) {
            changed = false;
            for (Mod m : mods) {
                for (Map<String, String> dep : dependencies(m)) {
                    Mod other = byId.get(dep.get("modId"));
                    if (other == null || other.source.equals(m.source) || !sameNames(m.source, other.source)) continue;
                    String newer = Converter.compare(m.source, other.source) > 0 ? m.source : other.source;
                    m.source = other.source = newer;
                    changed = true;
                }
            }
        }
    }

    /**
     * Whether two game versions have the same names and API, so that mods for them can be read alike. Only 1.20.1,
     * a fix release of 1.20, is known to: 1.20.2 and later changed both.
     */
    static boolean sameNames(String a, String b) {
        return a.equals(b) || Set.of("1.20", "1.20.1").containsAll(List.of(a, b));
    }
    // ---- mods.toml ----

    private boolean describe(Mod m) {
        m.toml = Toml.parse(new String(m.files.get("META-INF/mods.toml"), StandardCharsets.UTF_8));
        List<Map<String, String>> declared = m.toml.tables("mods");
        if (declared.isEmpty()) {
            m.report.blockers.add("mods.toml declares no mod");
            return false;
        }
        m.id = declared.get(0).get("modId");
        String range = null, forgeRange = null;
        for (Map<String, String> dep : dependencies(m)) {
            if ("minecraft".equals(dep.get("modId"))) range = dep.getOrDefault("versionRange", "");
            if ("forge".equals(dep.get("modId"))) forgeRange = dep.get("versionRange");
            if ("neoforge".equals(dep.get("modId"))) {
                m.report.blockers.add("NeoForge before 1.20.5 is not supported");
                return false;
            }
        }
        Set<String> candidates = SourceVersion.mentioned(range, m.fileName);
        if (candidates.isEmpty()) candidates = SourceVersion.guessForge(forgeRange, m.toml.root().get("loaderVersion"), m.files.get("pack.mcmeta"));
        m.source = m.parent != null ? m.parent.source : SourceVersion.best(candidates, Converter.classFiles(m.files), v -> {
            try {
                return readable(v) ? converter.game(v).srg().classes() : null;
            } catch (IOException e) {
                return null;
            }
        });
        if (m.source == null) {
            m.report.blockers.add("cannot tell which Minecraft version this Forge mod was built for");
            return false;
        }
        if (m.parent == null) m.report.title = m.fileName + ": Forge " + m.source + " -> Fabric " + converter.target.version;
        if (!readable(m.source)) {
            m.report.blockers.add("Forge for Minecraft " + m.source + " uses other names; only 1.17 to 1.20.4 can be read");
            return false;
        }
        if (!converter.target.version.startsWith(Converter.BUILT_FOR)) {
            m.report.blockers.add("Forge mods can only be converted to " + Converter.BUILT_FOR + ", which the Forge API layer is built for");
        }
        String loader = m.toml.root().getOrDefault("modLoader", "javafml");
        // "lowcodefml" is for jars without code of their own.
        if (!loader.equals("javafml") && !loader.equals("lowcodefml")) m.report.blockers.add("needs the '" + loader + "' language loader");
        transformers(m);
        return true;
    }

    /** Forge used SRG member names with Mojang class names in exactly these versions. */
    private static boolean readable(String version) {
        return Converter.compare(version, "1.17") >= 0 && Converter.compare(version, "1.20.4") <= 0;
    }

    /** Code that rewrites the game in ways only Forge's loader understands. */
    private static void transformers(Mod m) {
        byte[] coremods = m.files.get("META-INF/coremods.json");
        if (coremods != null) {
            Converter.json(coremods).entrySet().forEach(e -> m.report.blockers.add("coremod '" + e.getKey() + "' ("
                    + e.getValue().getAsString() + ") rewrites game code with a script; it needs a hand-written mixin"));
        }
        for (String service : List.of("cpw.mods.modlauncher.api.ITransformationService", "cpw.mods.modlauncher.serviceapi.ILaunchPluginService",
                "net.minecraftforge.forgespi.locating.IModLocator", "net.minecraftforge.forgespi.locating.IDependencyLocator",
                "net.minecraftforge.forgespi.language.IModLanguageProvider")) {
            byte[] data = m.files.get("META-INF/services/" + service);
            if (data != null) m.report.blockers.add("plugs into Forge's loader as " + service.substring(service.lastIndexOf('.') + 1)
                    + " (" + new String(data, StandardCharsets.UTF_8).strip().replaceAll("\\s+", ", ") + ")");
        }
    }

    // ---- jar-in-jar ----

    /**
     * Takes the bundled jars out of a mod. Forge mods are returned to be converted as mods of their own, libraries that
     * do not touch the game are kept as Fabric libraries, and what the loader brings itself is left out. A library that
     * uses the game without being a mod cannot be converted yet.
     */
    private static List<Mod> unbundle(Mod m) {
        List<Mod> found = new ArrayList<>();
        for (String path : m.files.keySet().stream().filter(f -> f.startsWith("META-INF/jarjar/") && f.endsWith(".jar")).toList()) {
            byte[] data = m.files.remove(path);
            if (provided(data)) continue;
            String name = path.substring(path.lastIndexOf('/') + 1);
            Map<String, byte[]> files;
            try {
                files = Game.unzip(data);
            } catch (IOException e) {
                m.report.blockers.add("cannot read the bundled " + path + ": " + e.getMessage());
                continue;
            }
            String manifest = new String(files.getOrDefault("META-INF/MANIFEST.MF", new byte[0]), StandardCharsets.UTF_8);
            boolean library = Pattern.compile("(?m)^FMLModType:\\s*(?:GAME)?LIBRARY\\s*$").matcher(manifest).find();
            if (files.containsKey("META-INF/mods.toml") && !library) {
                Mod inner = new Mod(name, files, m.report);
                inner.parent = m;
                found.add(inner);
            } else if (Converter.classFiles(files).stream().map(c -> new String(c, StandardCharsets.ISO_8859_1))
                    .noneMatch(c -> c.contains("net/minecraft/") || c.contains("net/minecraftforge/") || c.contains("com/mojang/blaze3d"))) {
                m.libraries.put("META-INF/jars/" + name, library(name, files));
            } else {
                m.report.blockers.add("a bundled library that uses the game without being a mod is not supported: " + name);
            }
        }
        return found;
    }

    /** A plain jar with the fabric.mod.json that lets Fabric load it from inside another. */
    private static byte[] library(String name, Map<String, byte[]> files) {
        if (!files.containsKey("fabric.mod.json")) {
            // The file name without its version, so that two mods bundling the same library count as one.
            String id = ("uc_lib_" + name.replaceAll("\\.jar$", "").replaceAll("-[0-9].*$", "")).toLowerCase(java.util.Locale.ROOT)
                    .replaceAll("[^a-z0-9_-]+", "_");
            Matcher version = Pattern.compile("-([0-9][\\w.+-]*)\\.jar$").matcher(name);
            JsonObject meta = new JsonObject();
            meta.addProperty("schemaVersion", 1);
            meta.addProperty("id", id.length() > 64 ? id.substring(0, 64) : id);
            meta.addProperty("version", version.find() ? version.group(1) : "0.0.0");
            files.put("fabric.mod.json", Converter.bytes(meta));
        }
        try {
            return Converter.zip(files);
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    /** Puts a mod's bundled jars, and the mod itself if it was bundled, where Fabric looks for them. */
    private static void pack(Mod m) throws IOException {
        if (m.out == null) return;
        m.out.putAll(m.libraries);
        List<String> bundled = new ArrayList<>(m.libraries.keySet());
        if (!bundled.isEmpty()) bundle(m.out, bundled);
        if (m.parent == null || m.parent.out == null) return;
        String path = "META-INF/jars/" + m.fileName;
        m.parent.out.put(path, Converter.zip(m.out));
        bundle(m.parent.out, List.of(path));
    }

    private static void bundle(Map<String, byte[]> out, List<String> paths) {
        byte[] file = out.get("fabric.mod.json");
        if (file == null) return;
        JsonObject meta = Converter.json(file);
        JsonArray jars = meta.has("jars") ? meta.getAsJsonArray("jars") : new JsonArray();
        for (String path : paths) {
            JsonObject o = new JsonObject();
            o.addProperty("file", path);
            jars.add(o);
        }
        meta.add("jars", jars);
        out.put("fabric.mod.json", Converter.bytes(meta));
    }

    /** A bundled library that the loader brings itself (MixinExtras, part of Fabric Loader): every class of it is that library's. */
    static boolean provided(byte[] jar) {
        List<String> classes;
        try {
            classes = Game.unzip(jar).keySet().stream().filter(n -> n.endsWith(".class") && !n.endsWith("module-info.class")).toList();
        } catch (java.io.IOException e) {
            return false;
        }
        return !classes.isEmpty() && classes.stream().allMatch(n -> n.startsWith("com/llamalad7/mixinextras/"));
    }

    private static List<Map<String, String>> dependencies(Mod m) {
        List<Map<String, String>> out = new ArrayList<>();
        for (Map<String, String> mod : m.toml.tables("mods")) out.addAll(m.toml.tables("dependencies." + mod.get("modId")));
        return out;
    }

    private static boolean required(Map<String, String> dep) {
        return !"false".equals(dep.get("mandatory"));
    }

    // ---- conversion ----

    private void convert(String source, List<Mod> mods) throws IOException {
        Set<String> together = new TreeSet<>(converter.providedIds);
        together.addAll(inRun);
        Map<String, String> versions = new HashMap<>(converter.providedVersions);
        for (Mod m : mods) m.toml.tables("mods").forEach(t -> versions.put(t.get("modId"), version(m.files, t)));
        for (Mod m : mods) {
            if (m.parent == null) {
                m.report.modId = m.id;
                m.report.modName = m.toml.tables("mods").get(0).getOrDefault("displayName", m.id);
            }
            for (Map<String, String> dep : dependencies(m)) {
                String other = dep.get("modId");
                if (Set.of("minecraft", "forge").contains(other)) continue;
                if (required(dep)) m.report.requires.add(other);
                if (required(dep) && !together.contains(other)) {
                    m.report.missingMod(other);
                    continue;
                }
                String needed = dep.getOrDefault("versionRange", ""), found = versions.get(other);
                if (found != null && !found.equals("0.0.0") && !VersionRanges.maven(needed, found)) m.report.range(other, needed, found);
            }
        }

        Game from;
        Game.Mojang srg;
        try {
            from = converter.game(source);
            srg = from.srg();
        } catch (IOException e) {
            for (Mod m : mods) {
                m.report.unavailable = true;
                m.report.blockers.add("could not load Minecraft " + source + " or its Forge names: " + e.getMessage());
            }
            return;
        }
        Map<String, ClassInfo> named = new HashMap<>();
        for (Mod m : mods) {
            named.putAll(Converter.infos(m.files));
            for (byte[] jar : m.libraries.values()) named.putAll(Converter.infos(Game.unzip(jar)));
        }
        Universe namedUniverse = new Universe(List.of(named, srg.classes()));
        SrgRemapper names = new SrgRemapper(srg.toIntermediary(), namedUniverse);
        Bridge bridge = converter.bridge(from);
        bridge.used.clear();
        for (Mod m : mods) {
            m.adapter = new ForgeAdapter(namedUniverse, m.report);
            Set<String> texts = texts(m);
            m.out = new LinkedHashMap<>();
            for (var e : m.files.entrySet()) {
                byte[] data = e.getValue();
                if (Converter.isClass(e.getKey())) {
                    ClassWriter w = new ClassWriter(0);
                    new ClassReader(m.adapter.adapt(data)).accept(new ClassRemapper(w, names), 0);
                    data = w.toByteArray();
                } else if (texts.contains(e.getKey())) {
                    data = names.text(new String(data, StandardCharsets.UTF_8)).getBytes(StandardCharsets.UTF_8);
                }
                m.out.put(e.getKey(), data);
            }
            if (m.adapter.modClasses.isEmpty() && !"lowcodefml".equals(m.toml.root().get("modLoader"))) m.report.blockers.add("no class annotated with @Mod was found");
        }

        if (converter.target.named) {
            // The mods' own members make way for the game's, which are about to become readable.
            Map<String, ClassInfo> mine = new HashMap<>();
            for (Mod m : mods) mine.putAll(Converter.infos(m.out));
            Clashes clashes = new Clashes(mine, mods.stream().flatMap(m -> Converter.classFiles(m.out).stream()).toList(),
                    new Universe(List.of(mine, from.classes, converter.provided)), new Universe(List.of(converter.target.classes)), bridge);
            if (clashes.count() > 0) for (Mod m : mods) m.out.replaceAll((n, d) -> Converter.isClass(n) ? clashes.apply(d) : d);
        }
        for (Mod m : mods) {
            Set<String> texts = texts(m);
            m.out.replaceAll((n, d) -> Converter.isClass(n) ? bridge.apply(d)
                    : texts.contains(n) ? bridge.text(new String(d, StandardCharsets.UTF_8)).getBytes(StandardCharsets.UTF_8) : d);
            Mixins.inlineRefmaps(m.out, mixinConfigs(m));
        }

        Rules rules = converter.rules(from);
        rules.source(source, true);
        Game target = converter.target;
        for (Mod m : mods) m.out.replaceAll((n, d) -> Converter.isClass(n) ? rules.classes(d, target.classes) : d);
        List<Map<String, byte[]>> profileMaps = mods.stream().map(m -> m.out).toList();
        Set<String> profiles = Converter.compare(target.version, "1.21.9") >= 0 ? GameProfiles.reparent(profileMaps) : Set.of();
        MixinGames games = new MixinGames(from, target, rules.after(bridge, target.classes));
        Universe unlinked = new Universe(List.of(all(mods), target.classes, converter.provided));
        for (Mod m : mods) {
            new MixinRetarget(games, rules, unlinked, true, m.report).apply(m.out, MixinNames.listed(m.out, mixinConfigs(m)).keySet());
        }
        Universe linked = new Universe(List.of(all(mods), target.classes, converter.provided));
        rules.accessors(mods.stream().flatMap(m -> m.out.entrySet().stream()).filter(e -> Converter.isClass(e.getKey())).map(Map.Entry::getValue).toList(), linked);
        for (Mod m : mods) {
            rules.used.clear();
            rules.stubbed.clear();
            m.out.replaceAll((n, d) -> Converter.isClass(n) ? rules.members(d, linked) : d);
            rules.stubbed.forEach(m.report.warnings::add);
            if (!rules.used.isEmpty()) m.report.warnings.add("translated " + rules.used.size() + " uses of changed game code");
        }
        if (!profiles.isEmpty()) GameProfiles.adaptUses(profileMaps, profiles, mods.get(0).report);

        Set<String> mixinClasses = new TreeSet<>();
        for (Mod m : mods) mixinClasses.addAll(MixinNames.listed(m.out, mixinConfigs(m)).keySet());
        DataGenOnly dataGen = new DataGenOnly(mods.stream().map(m -> m.out).toList(), mixinClasses);
        if (!dataGen.isEmpty()) for (Mod m : mods) m.out.replaceAll((n, d) -> Converter.isClass(n) ? dataGen.strip(d) : d);

        Map<String, ClassInfo> own = all(mods);
        Remapper forTarget = chain(names, bridge);
        Universe closed = new Universe(List.of(own, target.classes, converter.provided));
        Universe before = new Universe(List.of(own, rules.renamed(Converter.bridged(from, bridge, mods.get(0).report), target.classes), converter.provided));
        Set<String> tags = new TreeSet<>();
        for (Mod m : mods) OldRecipes.tags(m.files.keySet(), tags);
        for (Mod m : mods) {
            m.out.replaceAll((n, d) -> Converter.isClass(n) ? GameAnnotations.strip(d, c -> closed.get(c) != null) : d);
            List<byte[]> classes = m.out.entrySet().stream().filter(e -> Converter.isClass(e.getKey())).map(Map.Entry::getValue).toList();
            access(m, classes, closed, forTarget);
            JsonObject meta = meta(m);
            Converter.FabricMod shaped = new Converter.FabricMod(m.out, meta);
            Map<String, ClassInfo> game = m.access.widened();
            Universe now = new Universe(List.of(own, ForgeLayerMixins.overlay(game), game, converter.provided));
            m.report.now = now;
            m.report.before = before;
            new Verifier(target, now, before, rules, true, converter.hasFabricApi, m.report).games(games).verify(classes, Converter.mixins(shaped));
            libraries(m.report, classes, now, FORGE_LIBRARY, "net/minecraftforge/", "Forge");
            serverConfig(m, classes);
            dataGen.demote(m.report, m.out.keySet());
            m.out.put("fabric.mod.json", Converter.bytes(meta));
            m.out = converter.resources(m.out, source);
            T21Data.convert(m.out, source, converter.target.version, m.report); // tinkers21
            if (Converter.compare(source, "1.21") < 0) PaintingData.convert(m.out, m.report);
            if (Converter.compare(source, "1.20.5") < 0) {
                OldRecipes recipes = oldRecipes(tags, converter.hasFabricApi, source, converter.target.version);
                recipes.convert(m.out, m.report);
                if (recipes.usedConditions()) {
                    meta.getAsJsonObject("depends").addProperty(ForgeDataConditions.DEPENDENCY, "*");
                    m.out.put("fabric.mod.json", Converter.bytes(meta));
                }
            }
        }
    }

    static OldRecipes oldRecipes(Set<String> tags, boolean fabricApi, String source, String target) {
        return new OldRecipes(tags).fabricConditions(fabricApi).requireTrimPattern(OldRecipes.needsTrimPattern(source, target));
    }

    private static Map<String, ClassInfo> all(List<Mod> mods) {
        Map<String, ClassInfo> out = new HashMap<>();
        for (Mod m : mods) out.putAll(Converter.infos(m.out));
        return out;
    }

    static Remapper chain(Remapper a, Remapper b) {
        return new Remapper() {
            @Override
            public String map(String name) {
                String r = a.map(name);
                return b.map(r == null ? name : r);
            }

            @Override
            public String mapMethodName(String owner, String name, String desc) {
                return b.mapMethodName(owner, a.mapMethodName(owner, name, desc), desc);
            }

            @Override
            public String mapFieldName(String owner, String name, String desc) {
                return b.mapFieldName(owner, a.mapFieldName(owner, name, desc), desc);
            }
        };
    }

    private void access(Mod m, List<byte[]> classes, Universe now, Remapper names) {
        m.access = new AccessTransformer(converter.target);
        byte[] file = m.files.get("META-INF/accesstransformer.cfg");
        if (file != null) m.access.read(new String(file, StandardCharsets.UTF_8), names);
        for (byte[] c : classes) m.access.open(c, now);
        if (!m.access.absent.isEmpty()) {
            m.report.warnings.add(m.access.absent.size() + " access transformer entries name things the game no longer has: "
                    + String.join("; ", m.access.absent));
        }
        if (m.access.isEmpty()) return;
        if (m.access.implied > 0) m.report.warnings.add("opened " + m.access.implied + " more members that Forge itself, or the older game, left open");
        m.out.put(m.id + ".accesswidener", m.access.widener().getBytes(StandardCharsets.UTF_8));
    }

    /** Mixin configs live in the manifest on Forge. */
    private static List<String> mixinConfigs(Mod m) {
        String manifest = new String(m.files.getOrDefault("META-INF/MANIFEST.MF", new byte[0]), StandardCharsets.UTF_8).replaceAll("\r?\n ", "");
        Matcher line = Pattern.compile("(?m)^MixinConfigs:\\s*(.*?)\\s*$").matcher(manifest);
        List<String> out = new ArrayList<>();
        if (line.find()) for (String c : line.group(1).split("\\s*,\\s*")) if (m.files.containsKey(c)) out.add(c);
        return out;
    }

    /** Text files that contain game names: the refmaps of mixin configs. */
    private static Set<String> texts(Mod m) {
        Set<String> out = new TreeSet<>();
        for (String config : mixinConfigs(m)) {
            JsonObject json = Converter.json(m.files.get(config));
            if (json.has("refmap")) out.add(json.get("refmap").getAsString());
        }
        return out;
    }

    /** Reports classes the loader would have supplied. Those under {@code api} are checked by the {@link Verifier}. */
    static void libraries(Report report, List<byte[]> classes, Universe now, Pattern libraries, String api, String loader) {
        Set<String> seen = new TreeSet<>();
        for (byte[] c : classes) {
            new ClassReader(c).accept(new ClassRemapper(new ClassWriter(0), new Remapper() {
                @Override
                public String map(String name) {
                    if (libraries.matcher(name).matches() && !name.startsWith(api)) seen.add(name);
                    return null;
                }
            }), ClassReader.SKIP_FRAMES);
        }
        for (String s : seen) if (now.get(s) == null) report.blockers.add("missing class " + s + ", from a library " + loader + " includes");
    }

    private static void serverConfig(Mod m, List<byte[]> classes) {
        for (byte[] c : classes) {
            String text = new String(c, StandardCharsets.ISO_8859_1);
            if (text.contains("net/minecraftforge/fml/config/ModConfig$Type") && text.contains("registerConfig") && text.contains("SERVER")) {
                m.report.warnings.add("has a server config; it is loaded with the world but not sent to clients that join a dedicated server");
                return;
            }
        }
    }

    // ---- fabric.mod.json ----

    private JsonObject meta(Mod m) {
        List<Map<String, String>> declared = m.toml.tables("mods");
        Map<String, String> first = declared.get(0);
        JsonObject meta = new JsonObject();
        meta.addProperty("schemaVersion", 1);
        meta.addProperty("id", m.id);
        meta.addProperty("version", version(m.files, first));
        meta.addProperty("name", first.getOrDefault("displayName", m.id));
        meta.addProperty("description", first.getOrDefault("description", "").strip());
        meta.addProperty("environment", "*");
        if (declared.size() > 1) {
            JsonArray provides = new JsonArray();
            declared.stream().skip(1).forEach(t -> provides.add(t.get("modId")));
            meta.add("provides", provides);
        }
        JsonObject depends = new JsonObject();
        depends.addProperty("minecraft", converter.target.version);
        depends.addProperty("universalcraft", "*");
        JsonArray after = new JsonArray();
        Set<String> ids = new TreeSet<>();
        declared.forEach(t -> ids.add(t.get("modId")));
        for (Map<String, String> dep : dependencies(m)) {
            String other = dep.get("modId");
            if (Set.of("minecraft", "forge").contains(other) || ids.contains(other)) continue;
            // A forced mod with the wrong version of another must still pass Fabric's own check.
            if (required(dep)) depends.addProperty(other, m.report.ranges.containsKey(other) ? "*" : versionRange(dep.getOrDefault("versionRange", "*")));
            // Forge constructs a mod after everything it depends on, unless told otherwise.
            if (required(dep) || "AFTER".equals(dep.get("ordering"))) after.add(other);
        }
        meta.add("depends", depends);
        if (!m.access.isEmpty()) meta.addProperty("accessWidener", m.id + ".accesswidener");
        List<String> mixins = mixinConfigs(m);
        if (!mixins.isEmpty()) {
            JsonArray configs = new JsonArray();
            mixins.forEach(configs::add);
            meta.add("mixins", configs);
        }

        JsonObject forge = new JsonObject();
        JsonArray list = new JsonArray();
        for (Map<String, String> t : declared) {
            JsonObject o = new JsonObject();
            String id = t.get("modId");
            o.addProperty("id", id);
            o.addProperty("name", t.getOrDefault("displayName", id));
            o.addProperty("version", version(m.files, t));
            o.add("classes", m.adapter.modClasses.getOrDefault(id, new JsonArray()));
            list.add(o);
        }
        forge.add("mods", list);
        forge.add("after", after);
        forge.add("subscribers", m.adapter.subscribers);
        if (!m.adapter.holders.isEmpty()) forge.add("holders", m.adapter.holders); // mantle27: @ObjectHolder fields
        Converter.custom(meta).add("universalcraft:forge", forge);
        return meta;
    }

    static String version(Map<String, byte[]> files, Map<String, String> mod) {
        String version = mod.getOrDefault("version", "0.0.0");
        if (!version.contains("${")) return version;
        String manifest = new String(files.getOrDefault("META-INF/MANIFEST.MF", new byte[0]), StandardCharsets.UTF_8);
        Matcher v = Pattern.compile("(?m)^Implementation-Version: (\\S+)").matcher(manifest);
        return v.find() ? v.group(1) : "0.0.0";
    }

    /** A Maven version range as a Fabric version predicate. Ranges Fabric cannot express become "any". */
    static String versionRange(String range) {
        String r = range.replace(" ", "");
        if (r.matches("[\\w.+-]+")) return ">=" + r;
        Matcher m = Pattern.compile("([\\[(])([^,\\[\\]()]*)(,?)([^,\\[\\]()]*)([\\])])").matcher(r);
        if (!m.matches()) return "*";
        String low = m.group(2), high = m.group(4);
        if (m.group(3).isEmpty()) return low;
        StringBuilder out = new StringBuilder();
        if (!low.isEmpty()) out.append(m.group(1).equals("[") ? ">=" : ">").append(low);
        if (!high.isEmpty()) out.append(out.isEmpty() ? "" : " ").append(m.group(5).equals("]") ? "<=" : "<").append(high);
        return out.isEmpty() ? "*" : out.toString();
    }
}
