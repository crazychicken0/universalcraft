package dev.universalcraft.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Converts one mod jar to Fabric on the target version, or explains why it cannot. */
public final class Converter {
    /** Stored in converted jars, so an unchanged input is not converted again. Bump when output changes. */
    public static final String REVISION = "27";
    public static final String MARKER = "universalcraft:source";

    /** The version whose intermediary names rules may use besides those of the source. */
    static final String RULES_VERSION = "1.21.10";
    /** The Minecraft version this jar, and so its NeoForge API layer, was compiled against. */
    public static final String BUILT_FOR = builtFor();

    static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private final Path cache;
    /** The rules under the names in use for the mod being converted. */
    private Rules rules;
    private final Map<String, Rules> ruleSets = new HashMap<>();
    final Game target;
    /** Recently used versions. Each takes hundreds of megabytes, and mods may name many, so old ones are dropped. */
    private final Map<String, Game> games = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Game> eldest) {
            return size() > 2;
        }
    };
    private final Map<String, Bridge> bridges = new HashMap<>();
    final Set<String> providedIds;
    final Map<String, ClassInfo> provided = new HashMap<>();
    /** Versions of the installed mods, where their fabric.mod.json gives one. */
    final Map<String, String> providedVersions = new HashMap<>();
    final boolean hasFabricApi;
    /** NeoForge's own classes for one game version, when the user gave a NeoForge jar; see {@link NeoCarry}. */
    NeoCarry neoCarry;

    /**
     * @param providedIds  mod ids that will be present at runtime
     * @param providedJars jars whose classes mods may link against, when not already on the classpath
     */
    public Converter(String targetVersion, Path cache, Set<String> providedIds, Collection<byte[]> providedJars) throws IOException {
        this.cache = cache;
        this.target = new Game(targetVersion, cache);
        this.providedIds = new TreeSet<>(providedIds);
        int at = 0;
        for (byte[] jar : providedJars) {
            at++;
            try {
                addProvided(jar);
            } catch (IOException | RuntimeException e) {
                System.err.println("UniversalCraft: the " + at + ". of the jars installed beside the mods cannot be read, so it is ignored: " + e);
            }
        }
        hasFabricApi = this.providedIds.contains("fabric-api") || this.providedIds.contains("fabric-api-base");
    }

    /** Fills gaps of the NeoForge layer from this NeoForge jar, for mods made for its game version. Never downloaded. */
    public void carryNeoForge(byte[] jar) throws IOException {
        neoCarry = new NeoCarry(jar);
    }

    private static String builtFor() {
        try (var in = Converter.class.getResourceAsStream("/universalcraft/target.txt")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).strip();
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private void addProvided(byte[] jar) throws IOException {
        Map<String, byte[]> files = Game.unzip(jar);
        byte[] meta = files.get("fabric.mod.json");
        if (meta != null) {
            JsonObject o = json(meta);
            providedIds.add(o.get("id").getAsString());
            if (o.has("version")) providedVersions.put(o.get("id").getAsString(), o.get("version").getAsString());
        }
        for (var e : files.entrySet()) {
            if (e.getKey().endsWith(".jar")) {
                try {
                    addProvided(e.getValue());
                } catch (java.util.zip.ZipException x) { // the rest of the mod still counts
                    System.err.println("UniversalCraft: " + e.getKey() + ", bundled in an installed mod, cannot be read, so it is ignored: " + x.getMessage());
                }
            } else if (isClass(e.getKey())) {
                ClassInfo c = ClassInfo.read(e.getValue());
                provided.put(c.name, c);
            }
        }
    }

    /** {@code jar} is null when the mod is blocked and {@code force} was not set. */
    public record Result(byte[] jar, Report report) { }

    public static String fingerprint(byte[] input, String targetVersion) {
        return REVISION + ":" + targetVersion + ":" + Game.hash("SHA-256", input);
    }

    public static String outputName(Path in) {
        return "uc-" + in.getFileName();
    }

    /** Converts several jars, letting Forge and NeoForge mods among them link against each other. */
    public Map<String, Result> convertAll(Map<String, byte[]> inputs, java.util.function.Predicate<String> force) throws IOException {
        Map<String, Result> out = new LinkedHashMap<>();
        List<ForgePath.Mod> forge = new ArrayList<>();
        List<NeoPath.Jar> neoforge = new ArrayList<>();
        for (var e : inputs.entrySet()) {
            try {
                Map<String, byte[]> files = Game.unzip(e.getValue());
                if (isForge(files)) forge.add(new ForgePath.Mod(e.getKey(), files));
                else if (isNeoForge(files)) neoforge.add(NeoPath.root(e.getKey(), files));
                else out.put(e.getKey(), convert(e.getKey(), e.getValue(), force.test(e.getKey())));
            } catch (java.util.zip.ZipException x) {
                out.put(e.getKey(), unreadable(e.getKey(), x)); // one broken jar must not stop the others
            }
        }
        new ForgePath(this).convert(forge);
        for (ForgePath.Mod m : forge) out.put(m.fileName, finish(m.out, inputs.get(m.fileName), m.report, force.test(m.fileName)));
        new NeoPath(this).convert(neoforge);
        for (NeoPath.Jar j : neoforge) out.put(j.fileName, finish(j.out, inputs.get(j.fileName), j.report, force.test(j.fileName)));
        Map<String, Result> ordered = new LinkedHashMap<>(); // callers match the results to their input by position
        for (String name : inputs.keySet()) ordered.put(name, out.get(name));
        return ordered;
    }

    private Result unreadable(String fileName, IOException why) {
        Report report = new Report();
        report.title = fileName;
        report.blockers.add(fileName + " is not a jar that can be read: " + why.getMessage());
        return new Result(null, report);
    }

    private static boolean isNeoForge(Map<String, byte[]> files) {
        // Some jars also hold a fabric.mod.json that was never meant to be read.
        return files.containsKey("META-INF/neoforge.mods.toml") && (!files.containsKey("fabric.mod.json") || JarNames.mojang(classFiles(files)));
    }

    private static boolean isForge(Map<String, byte[]> files) {
        return files.containsKey("META-INF/mods.toml") && !files.containsKey("fabric.mod.json") && !files.containsKey("META-INF/neoforge.mods.toml");
    }

    public Result convert(String fileName, byte[] input, boolean force) throws IOException {
        Report report = new Report();
        Map<String, byte[]> files = Game.unzip(input);
        if (isForge(files) || isNeoForge(files)) return convertAll(Map.of(fileName, input), f -> force).get(fileName);
        if (Forge112.matches(files)) { // forge112: needs the layer of the 26.4 build
            Result old = Forge112.convert(this, fileName, input, files, force);
            if (old != null) return old;
        }
        Map<String, byte[]> out;
        // From 26.1 on Fabric mods use Mojang's names as well.
        boolean mojang = JarNames.mojang(classFiles(files)) && !forNamedGame(fileName, files);
        if (files.containsKey("fabric.mod.json")) {
            if (mojang) report.blockers.add("has a fabric.mod.json, but its code uses Mojang's names for the game, which Fabric does not");
            out = fabric(fileName, files, report);

        } else {
            String why = files.containsKey("mcmod.info") ? "Forge mods for Minecraft 1.12 and older are not supported"
                    : files.containsKey("quilt.mod.json") ? "Quilt-only mods are not supported"
                    : "this is not a Fabric, Forge or NeoForge mod";
            report.title = fileName;
            report.blockers.add(why);
            return new Result(null, report);
        }
        return finish(out, input, report, force);
    }

    private static boolean forNamedGame(String fileName, Map<String, byte[]> files) {
        if (!files.containsKey("fabric.mod.json")) return false;
        JsonElement deps = json(files.get("fabric.mod.json")).get("depends");
        JsonElement range = deps == null || !deps.isJsonObject() ? null : deps.getAsJsonObject().get("minecraft");
        return SourceVersion.mentioned(range == null ? fileName : range.toString()).stream().anyMatch(v -> compare(v, "26") >= 0);
    }

    private Result finish(Map<String, byte[]> out, byte[] input, Report report, boolean force) throws IOException {
        if (out == null || report.missingMod || !report.ok() && !force) return new Result(null, report);
        StandIns.moved(out);
        if (!report.ok()) {
            ForcedMixins.apply(out, report);
            ForcedMixins.optional(out, report);
            StandIns.apply(out, report.now, report.before);
        }
        JsonObject meta = json(out.get("fabric.mod.json"));
        custom(meta).addProperty(MARKER, fingerprint(input, target.version));
        if (!report.ok()) custom(meta).addProperty("universalcraft:forced", true);
        out.put("fabric.mod.json", bytes(meta));
        return new Result(zip(out), report);
    }

    // ---- Fabric ----

    /** A Fabric jar with its bundled jars unpacked. */
    static final class FabricMod {
        final Map<String, byte[]> files;
        final JsonObject meta;
        final Map<String, FabricMod> nested = new LinkedHashMap<>();

        FabricMod(Map<String, byte[]> files) {
            this(files, json(files.get("fabric.mod.json")));
        }

        FabricMod(Map<String, byte[]> files, JsonObject meta) {
            this.files = files;
            this.meta = meta;
        }

        String id() {
            return meta.get("id").getAsString();
        }
    }

    private Map<String, byte[]> fabric(String fileName, Map<String, byte[]> files, Report report) throws IOException {
        FabricMod mod = unpack(files, report);
        inlineRefmaps(mod);
        String source = sourceVersion(mod, fileName);
        report.title = fileName + ": Fabric " + (source == null ? "(unknown version)" : source) + " -> Fabric " + target.version;
        Game from = null;
        if (source == null) {
            if (target.named && usesIds(mod)) {
                report.blockers.add("the mod does not say which Minecraft version it was built for, so its names cannot be translated");
                return null;
            }
            report.warnings.add("the mod does not say which Minecraft version it was built for; checks are weaker");
        } else {
            from = game(source, report);
            if (from == null) return null;
        }
        Map<String, ClassInfo> old = null;
        MixinGames games = null;
        if (from != null) {
            Bridge bridge = bridge(from);
            rules = rules(from);
            bridge.used.clear();
            if (target.named) clashes(mod, from, bridge, report);
            bridgeAll(mod, bridge);
            old = bridged(from, bridge, report);
            games = new MixinGames(from, target, rules.after(bridge, target.classes));
        }
        if (rules == null || from == null) rules = rules(target);
        rules.used.clear();
        rules.source(source);
        rulesTree(mod, null);
        List<Map<String, byte[]>> profileMaps = new ArrayList<>();
        Set<String> profiles = Set.of();
        if (compare(target.version, "1.21.9") >= 0) {
            GameProfiles.collect(mod, profileMaps);
            profiles = GameProfiles.reparent(profileMaps);
        }
        Map<String, ClassInfo> own = new HashMap<>();
        collect(mod, own);
        if (games != null) {
            retargetTree(mod, new MixinRetarget(games, rules, new Universe(List.of(own, target.classes, provided)), false, report));
            own = new HashMap<>();
            collect(mod, own);
        }
        rulesTree(mod, new Universe(List.of(own, target.classes, provided)));
        if (!profiles.isEmpty()) {
            GameProfiles.adaptUses(profileMaps, profiles, report);
            report.warnings.add("adapted " + profiles.size() + " GameProfile subclass(es)");
            if (!mod.meta.has("depends")) mod.meta.add("depends", new JsonObject());
            mod.meta.getAsJsonObject("depends").addProperty("universalcraft", "*");
        }
        noteRules(mod.meta, report);
        own = new HashMap<>();
        collect(mod, own);
        Universe now = new Universe(List.of(own, widen(mod, new Universe(List.of(own, target.classes, provided)), report), provided));
        Universe before = old == null ? null : new Universe(List.of(own, rules.renamed(old, target.classes), provided));
        fabricVersions(mod.meta, report);
        verifyTree(mod, source, now, before, games, report);
        report.now = now;
        report.before = before;
        return pack(mod, source, report);
    }

    /** Simple "depends" entries on the other installed mods whose versions are known; a mismatch would stop the game. */
    private void fabricVersions(JsonObject meta, Report report) {
        report.modId = meta.has("id") ? meta.get("id").getAsString() : "";
        report.modName = meta.has("name") ? meta.get("name").getAsString() : report.modId;
        JsonElement deps = meta.get("depends");
        if (deps == null || !deps.isJsonObject()) return;
        for (var e : deps.getAsJsonObject().entrySet()) {
            String id = e.getKey(), found = providedVersions.get(id);
            if (Set.of("minecraft", "java", "fabricloader", "universalcraft").contains(id) || id.startsWith("fabric")) continue;
            report.requires.add(id);
            if (found == null) continue;
            JsonArray any = e.getValue().isJsonArray() ? e.getValue().getAsJsonArray() : new JsonArray();
            if (!e.getValue().isJsonArray()) any.add(e.getValue());
            boolean holds = any.isEmpty();
            for (JsonElement p : any) holds |= VersionRanges.fabric(p.getAsString(), found);
            if (!holds) report.range(id, e.getValue().isJsonArray() ? e.getValue().toString() : e.getValue().getAsString(), found);
        }
    }

    /** Moves the mod's own members out of the way of names the game has on a target that runs under Mojang's names. */
    private void clashes(FabricMod mod, Game from, Bridge bridge, Report report) {
        Map<String, ClassInfo> own = new HashMap<>();
        collect(mod, own);
        List<byte[]> classes = new ArrayList<>();
        forEachClass(mod, classes::add);
        Clashes c = new Clashes(own, classes, new Universe(List.of(own, from.classes, provided)),
                new Universe(List.of(target.classes)), bridge);
        if (c.count() == 0) return;
        report.warnings.add("renamed " + c.count() + " of the mod's own members that would clash with Mojang's names: " + c);
        applyTree(mod, c);
    }

    private static boolean usesIds(FabricMod mod) {
        boolean[] found = {false};
        forEachClass(mod, c -> found[0] |= new String(c, StandardCharsets.ISO_8859_1).contains("net/minecraft/class_"));
        return found[0];
    }

    private static void applyTree(FabricMod mod, Clashes c) {
        mod.files.replaceAll((name, data) -> isClass(name) ? c.apply(data) : data);
        mod.nested.values().forEach(n -> applyTree(n, c));
    }

    private static void forEachClass(FabricMod mod, java.util.function.Consumer<byte[]> sink) {
        mod.files.forEach((name, data) -> {
            if (isClass(name)) sink.accept(data);
        });
        mod.nested.values().forEach(n -> forEachClass(n, sink));
    }

    /** Opens the members the mod uses that newer versions closed. Returns the game as the mod will then see it. */
    private Map<String, ClassInfo> widen(FabricMod mod, Universe now, Report report) {
        AccessTransformer access = new AccessTransformer(target);
        openTree(mod, access, now);
        if (access.isEmpty()) return target.classes;
        String file = mod.meta.has("accessWidener") ? mod.meta.get("accessWidener").getAsString() : null;
        String text = file == null || !mod.files.containsKey(file) ? "" : new String(mod.files.get(file), StandardCharsets.UTF_8);
        if (!text.isEmpty() && !text.stripLeading().matches("(?s)accessWidener\\s+v\\d\\s+" + (target.named ? "official" : "intermediary") + "\\s.*")) return target.classes;
        String more = access.widener();
        if (text.isEmpty()) {
            file = "universalcraft." + mod.id() + ".accesswidener";
            mod.meta.addProperty("accessWidener", file);
        } else {
            more = text + "\n" + more.substring(more.indexOf('\n') + 1);
        }
        mod.files.put(file, more.getBytes(StandardCharsets.UTF_8));
        report.warnings.add("opened " + access.implied + " members that the older game left open");
        return access.widened();
    }

    private static void openTree(FabricMod mod, AccessTransformer access, Universe now) {
        mod.files.forEach((name, data) -> {
            if (isClass(name)) access.open(data, now);
        });
        mod.nested.values().forEach(n -> openTree(n, access, now));
    }

    /** Renames classes when {@code now} is null, otherwise translates member uses against it. */
    private void rulesTree(FabricMod mod, Universe now) {
        mod.files.replaceAll((name, data) -> !isClass(name) ? data
                : now == null ? rules.classes(data, target.classes) : rules.members(data, now));
        mod.nested.values().forEach(n -> rulesTree(n, now));
    }

    /** Translated mods call the shim classes in this jar, so they need it installed. */
    private void noteRules(JsonObject meta, Report report) {
        if (rules.used.isEmpty()) return;
        report.warnings.add("translated " + rules.used.size() + " uses of changed game code");
        if (!meta.has("depends")) meta.add("depends", new JsonObject());
        meta.getAsJsonObject("depends").addProperty("universalcraft", "*");
    }

    /** Rules are written in intermediary names; a target under Mojang's names needs them translated as mods are. */
    Rules rules(Game from) throws IOException {
        String key = target.named ? from.version : "";
        Rules r = ruleSets.get(key);
        if (r != null) return r;
        if (!target.named) {
            r = Rules.load(s -> s);
        } else {
            // What a rule turns into is named as in the version rules are written against, which the source may lack.
            Bridge first = from.named ? null : bridge(from), second = bridge(game(RULES_VERSION));
            r = Rules.load(s -> first == null ? second.text(s) : first.text(s, second));
        }
        ruleSets.put(key, r);
        return r;
    }

    Bridge bridge(Game from) throws IOException {
        Bridge b = bridges.get(from.version);
        if (b == null) bridges.put(from.version, b = new Bridge(from, target, this::game));
        return b;
    }

    /** The original game under the names a bridged mod now uses, so before/after comparisons still line up. */
    static Map<String, ClassInfo> bridged(Game from, Bridge bridge, Report report) {
        if (bridge.note() != null) report.warnings.add(bridge.note());
        Map<String, ClassInfo> out = new HashMap<>();
        for (ClassInfo c : from.classes.values()) {
            ClassInfo m = Game.remap(c, bridge);
            out.put(m.name, m);
        }
        return out;
    }

    /** Applies the bridge; a source without intermediary ids needs the mod's own class hierarchy to find members. */
    private void bridgeAll(FabricMod mod, Bridge bridge) {
        Map<String, ClassInfo> own = new HashMap<>();
        collect(mod, own);
        bridge.own = own;
        bridgeTree(mod, bridge);
    }

    private static void bridgeTree(FabricMod mod, Bridge bridge) {
        Set<String> texts = new TreeSet<>();
        if (mod.meta.has("accessWidener")) texts.add(mod.meta.get("accessWidener").getAsString());
        for (String config : mixinConfigs(mod)) {
            JsonObject json = json(mod.files.get(config));
            if (json.has("refmap")) texts.add(json.get("refmap").getAsString());
        }
        mod.files.replaceAll((name, data) -> isClass(name) ? bridge.apply(data)
                : texts.contains(name) ? bridge.text(new String(data, StandardCharsets.UTF_8)).getBytes(StandardCharsets.UTF_8) : data);
        mod.nested.values().forEach(n -> bridgeTree(n, bridge));
    }

    private static void inlineRefmaps(FabricMod mod) {
        Mixins.inlineRefmaps(mod.files, mixinConfigs(mod));
        mod.nested.values().forEach(Converter::inlineRefmaps);
    }

    private static void retargetTree(FabricMod mod, MixinRetarget retarget) {
        retarget.apply(mod.files, mixins(mod).keySet());
        mod.nested.values().forEach(n -> retargetTree(n, retarget));
    }

    private static List<String> mixinConfigs(FabricMod mod) {
        List<String> out = new ArrayList<>();
        for (JsonElement e : array(mod.meta.get("mixins"))) {
            String name = e.isJsonObject() ? e.getAsJsonObject().get("config").getAsString() : e.getAsString();
            if (mod.files.containsKey(name)) out.add(name);
        }
        return out;
    }

    private FabricMod unpack(Map<String, byte[]> files, Report report) throws IOException {
        FabricMod mod = new FabricMod(files);
        JsonArray kept = new JsonArray();
        for (JsonElement e : array(mod.meta.get("jars"))) {
            String path = e.getAsJsonObject().get("file").getAsString();
            byte[] jar = files.get(path);
            if (jar == null) continue;
            Map<String, byte[]> inner = Game.unzip(jar);
            if (inner.containsKey("fabric.mod.json")) {
                FabricMod n = unpack(inner, report);
                // Bundled Fabric API modules target the old game; the installed Fabric API replaces them.
                if (hasFabricApi && n.id().startsWith("fabric-") && providedIds.contains(n.id())) {
                    files.remove(path);
                    continue;
                }
                mod.nested.put(path, n);
            }
            kept.add(e);
        }
        if (mod.meta.has("jars")) mod.meta.add("jars", kept);
        return mod;
    }

    private static void collect(FabricMod mod, Map<String, ClassInfo> into) {
        into.putAll(infos(mod.files));
        mod.nested.values().forEach(n -> collect(n, into));
    }

    static Map<String, ClassInfo> infos(Map<String, byte[]> files) {
        Map<String, ClassInfo> out = new HashMap<>();
        files.forEach((name, data) -> {
            if (!isClass(name)) return;
            ClassInfo c = ClassInfo.read(data);
            out.put(c.name, c);
        });
        return out;
    }

    private void verifyTree(FabricMod mod, String source, Universe now, Universe before, MixinGames games, Report report) {
        Map<String, Map<String, String>> mixins = mixins(mod);
        List<byte[]> classes = mod.files.entrySet().stream().filter(e -> isClass(e.getKey())).map(Map.Entry::getValue).toList();
        new Verifier(target, now, before, rules, false, hasFabricApi, report).games(games).verify(classes, mixins);
        behaviour(classes, source, report);
        mod.nested.values().forEach(n -> verifyTree(n, source, now, before, games, report));
    }

    /** Mixin class name to refmap entries, for every mixin config the mod declares. */
    static Map<String, Map<String, String>> mixins(FabricMod mod) {
        Map<String, Map<String, String>> out = new HashMap<>();
        for (String configName : mixinConfigs(mod)) {
            JsonObject config = json(mod.files.get(configName));
            byte[] refmapData = config.has("refmap") ? mod.files.get(config.get("refmap").getAsString()) : null;
            JsonObject refmap = refmapData == null ? new JsonObject() : json(refmapData).getAsJsonObject("mappings");
            String pkg = config.has("package") ? config.get("package").getAsString().replace('.', '/') + "/" : "";
            for (String side : List.of("mixins", "client", "server")) {
                for (JsonElement m : array(config.get(side))) {
                    String name = pkg + m.getAsString().replace('.', '/');
                    Map<String, String> refs = new HashMap<>();
                    if (refmap != null && refmap.has(name)) {
                        refmap.getAsJsonObject(name).entrySet().forEach(r -> refs.put(r.getKey(), r.getValue().getAsString()));
                    }
                    out.put(name, refs);
                }
            }
        }
        return out;
    }

    private Map<String, byte[]> pack(FabricMod mod, String source, Report report) throws IOException {
        for (var e : mod.nested.entrySet()) mod.files.put(e.getKey(), zip(pack(e.getValue(), source, report)));
        retarget(mod.meta);
        mod.files.put("fabric.mod.json", bytes(mod.meta));
        Map<String, byte[]> out = resources(mod.files, source);
        T21Data.convert(out, source, target.version, report); // tinkers21
        fabricTrimPatterns(out, source, target.version, report);
        return out;
    }

    static void fabricTrimPatterns(Map<String, byte[]> files, String source, String target, Report report) {
        if (OldRecipes.needsTrimPattern(source, target)) {
            new OldRecipes(Set.of()).trimPatternsOnly().convert(files, report);
        }
    }

    private void retarget(JsonObject meta) {
        for (String kind : List.of("depends", "breaks", "conflicts")) {
            if (!meta.has(kind)) continue;
            JsonObject deps = meta.getAsJsonObject(kind);
            for (String id : new ArrayList<>(deps.keySet())) {
                boolean fabricApi = id.equals("fabric") || id.startsWith("fabric-") && !id.equals("fabric-language-kotlin");
                if (!id.equals("minecraft") && !fabricApi) continue;
                if (!kind.equals("depends")) deps.remove(id);
                else if (id.equals("minecraft")) deps.addProperty(id, target.version);
                else {
                    // Fabric API renamed or merged many of its modules for 26.x; the whole still has its name.
                    if (target.named) deps.remove(id);
                    deps.addProperty(target.named ? "fabric-api" : id, "*");
                }
            }
        }
    }

    private String sourceVersion(FabricMod mod, String fileName) {
        JsonObject deps = mod.meta.getAsJsonObject("depends");
        String range = deps != null && deps.has("minecraft") ? deps.get("minecraft").toString() : null;
        return SourceVersion.best(SourceVersion.mentioned(range, fileName), classFiles(mod.files), v -> {
            Game g = game(v, new Report());
            return g == null ? null : g.classes;
        });
    }

    static List<byte[]> classFiles(Map<String, byte[]> files) {
        return files.entrySet().stream().filter(e -> isClass(e.getKey())).map(Map.Entry::getValue).toList();
    }

    Game game(String version) throws IOException {
        if (version.equals(target.version)) return target;
        Game g = games.get(version);
        if (g == null) games.put(version, g = new Game(version, cache));
        return g;
    }

    private Game game(String version, Report report) {
        try {
            return game(version);
        } catch (IOException e) {
            report.unavailable = true;
            report.blockers.add("could not load Minecraft " + version + " to compare against: " + e.getMessage());
            return null;
        }
    }

    // ---- shared fix-ups ----

    /** Changes that link fine but behave differently at runtime. */
    private void behaviour(List<byte[]> classes, String source, Report report) {
        if (source == null || compare(source, "1.21.2") >= 0 || compare(target.version, "1.21.2") < 0) return;
        for (byte[] c : classes) {
            String text = new String(c, StandardCharsets.ISO_8859_1);
            if (text.contains("net/minecraft/class_1792$class_1793") || text.contains("net/minecraft/class_4970$class_2251")
                    || text.contains("net/minecraft/world/item/Item$Properties") || text.contains("BlockBehaviour$Properties")) {
                // Since 1.21.2 each item and block has its id from the start: dev.universalcraft.b39 fills it in at registration.
                report.warnings.add("makes items or blocks without giving their id, as before 1.21.2; the id is filled in when each "
                        + "is registered (first in " + ClassInfo.read(c).name + ")");
                return;
            }
        }
    }

    Map<String, byte[]> resources(Map<String, byte[]> files, String source) {
        Map<String, byte[]> out = new LinkedHashMap<>();
        boolean singular = source != null && compare(source, "1.21") < 0 && compare(target.version, "1.21") >= 0;
        boolean pre1214 = source != null && compare(source, "1.21.4") < 0 && compare(target.version, "1.21.4") >= 0;
        files.forEach((name, data) -> {
            // Signatures cover the original bytes and would no longer verify.
            if (name.matches("META-INF/[^/]+\\.(SF|RSA|DSA|EC)")) return;
            out.put(singular ? singularDataPath(name) : name, pre1214 ? animationMetadata(name, data) : data);
        });
        WorldgenData.convert(out, source, target.version); // world26
        if (pre1214) {
            boolean modernItems = compare(target.version, "26.4") >= 0;
            if (modernItems && compare(source, "1.21.2") < 0) OldPostEffects.convert(out);
            for (String name : files.keySet()) {
                Matcher m = Pattern.compile("assets/([^/]+)/models/item/([^/]+)\\.json").matcher(name);
                if (!m.matches()) continue;
                String definition = "assets/" + m.group(1) + "/items/" + m.group(2) + ".json";
                if (out.containsKey(definition)) continue;
                JsonObject model = new JsonObject(), root = new JsonObject();
                model.addProperty("type", "minecraft:model");
                model.addProperty("model", m.group(1) + ":item/" + m.group(2));
                if (modernItems) OldItemModels.adapt(out, name, m.group(1), m.group(2), model);
                root.add("model", model);
                out.put(definition, bytes(root));
            }
        }
        ItemAtlas.convert(out, source, target.version);
        ResourceConditions.convert(out);
        return out;
    }

    /**
     * Before 1.21.4 an empty frame list enumerated the whole sheet. SpriteContents now does that only for
     * an absent list. An explicit [] makes a static sprite and 26.4 tries to upload the sheet into one frame.
     */
    static byte[] animationMetadata(String name, byte[] data) {
        if (!name.endsWith(".png.mcmeta") || !(name.startsWith("assets/") || name.contains("/assets/"))) return data;
        JsonObject root;
        try {
            root = json(data);
        } catch (RuntimeException ignored) {
            return data; // Let the resource loader report malformed metadata.
        }
        JsonElement animation = root.get("animation");
        if (animation == null || !animation.isJsonObject()) return data;
        JsonElement frames = animation.getAsJsonObject().get("frames");
        if (frames == null || !frames.isJsonArray() || frames.getAsJsonArray().size() != 0) return data;
        animation.getAsJsonObject().remove("frames");
        return bytes(root);
    }

    /** Minecraft 1.21 renamed these data pack folders from plural to singular. */
    static String singularDataPath(String name) {
        Matcher m = Pattern.compile("(data/[^/]+/)(tags/)?(recipes|loot_tables|advancements|predicates|item_modifiers|structures|functions|items|blocks|entity_types|fluids|game_events)/(.*)").matcher(name);
        if (!m.matches()) return name;
        String dir = m.group(3);
        boolean tagOnly = Set.of("items", "blocks", "entity_types", "fluids", "game_events").contains(dir);
        if (tagOnly && m.group(2) == null) return name;
        return m.group(1) + (m.group(2) == null ? "" : m.group(2)) + dir.substring(0, dir.length() - 1) + "/" + m.group(4);
    }

    static int compare(String a, String b) {
        String[] x = a.split("\\."), y = b.split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int c = Integer.compare(i < x.length ? Integer.parseInt(x[i]) : 0, i < y.length ? Integer.parseInt(y[i]) : 0);
            if (c != 0) return c;
        }
        return 0;
    }

    static boolean isClass(String path) {
        return path.endsWith(".class") && !path.startsWith("META-INF/") && !path.endsWith("module-info.class");
    }

    static JsonObject custom(JsonObject meta) {
        if (!meta.has("custom")) meta.add("custom", new JsonObject());
        return meta.getAsJsonObject("custom");
    }

    static JsonObject json(byte[] data) {
        return JsonParser.parseString(new String(data, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    static byte[] bytes(JsonObject o) {
        return GSON.toJson(o).getBytes(StandardCharsets.UTF_8);
    }

    private static JsonArray array(JsonElement e) {
        return e == null || !e.isJsonArray() ? new JsonArray() : e.getAsJsonArray();
    }

    static byte[] zip(Map<String, byte[]> files) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (ZipOutputStream out = new ZipOutputStream(buffer)) {
            // Folder entries too, as mods' own jars have them: a mod may ask its jar for a folder (TaCZ's default gun pack).
            java.util.Set<String> folders = new java.util.HashSet<>();
            for (var e : files.entrySet()) {
                String name = e.getKey();
                for (int slash = name.indexOf('/'); slash >= 0; slash = name.indexOf('/', slash + 1)) {
                    String folder = name.substring(0, slash + 1);
                    if (!folders.add(folder) || files.containsKey(folder)) continue;
                    out.putNextEntry(new ZipEntry(folder));
                    out.closeEntry();
                }
                out.putNextEntry(new ZipEntry(e.getKey()));
                out.write(e.getValue());
                out.closeEntry();
            }
        }
        return buffer.toByteArray();
    }
}
