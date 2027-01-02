package dev.universalcraft.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipException;

/**
 * Converts NeoForge mods. As with {@link ForgePath}, mods given together see each other. A jar may bundle others:
 * bundled mods are converted along with it, and bundled libraries are kept.
 */
final class NeoPath {
    /** Libraries NeoForge brings along. Mods may use them freely, so a missing class is a real problem. */
    private static final Pattern LIBRARY = Pattern.compile(
            "(?:com/electronwill/nightconfig|cpw/mods|org/apache/maven|net/jodah/typetools|net/neoforged)/.*");
    private static final Set<String> LOADER_IDS = Set.of("minecraft", "neoforge");

    /** One jar, given by the user or bundled in another. */
    static final class Jar {
        final String fileName;
        final Report report;
        final Map<String, byte[]> files;
        /** Bundled jars by their path in this one. */
        final Map<String, Jar> nested = new LinkedHashMap<>();
        /** Null for a library. */
        Toml toml;
        String id;
        String version = "0.0.0";
        String source;
        List<String> mixins = List.of();
        NeoAdapter adapter;
        AccessTransformer access;
        /** Set when the jar could be processed at all. */
        Map<String, byte[]> out;
        /** NeoForge's classes carried for this game version: their data is translated as a mod's is. */
        boolean carried;

        Jar(String fileName, Map<String, byte[]> files, Report report) {
            this.fileName = fileName;
            this.files = files;
            this.report = report;
        }

        void each(Consumer<Jar> action) {
            action.accept(this);
            nested.values().forEach(j -> j.each(action));
        }

        List<Map<String, String>> mods() {
            return toml == null ? List.of() : toml.tables("mods");
        }

        List<Map<String, String>> dependencies() {
            List<Map<String, String>> out = new ArrayList<>();
            for (Map<String, String> mod : mods()) out.addAll(toml.tables("dependencies." + mod.get("modId")));
            return out;
        }
    }

    private final Converter converter;
    /** Classes of bundled jars that were left out because the Fabric original is installed, for their hierarchy. */
    private final Map<String, ClassInfo> replaced = new HashMap<>();

    NeoPath(Converter converter) {
        this.converter = converter;
    }

    static Jar root(String fileName, Map<String, byte[]> files) {
        Report report = new Report();
        report.title = fileName;
        return new Jar(fileName, files, report);
    }

    void convert(List<Jar> roots) throws IOException {
        Map<String, List<Jar>> bySource = new TreeMap<>();
        for (Jar j : roots) if (describe(j)) bySource.computeIfAbsent(j.source, k -> new ArrayList<>()).add(j);
        for (var e : bySource.entrySet()) convert(e.getKey(), e.getValue());

        Map<String, Jar> byId = new HashMap<>();
        for (Jar root : roots) root.each(j -> j.mods().forEach(m -> byId.merge(m.get("modId"), root, (a, b) -> a.report.ok() ? a : b)));
        // A mod is only as good as the mods it needs. Repeat, since the problem can travel along a chain.
        for (boolean changed = true; changed; ) {
            changed = false;
            for (Jar root : roots) {
                if (!root.report.ok()) continue;
                Set<String> broken = new TreeSet<>();
                root.each(j -> j.dependencies().forEach(d -> {
                    Jar other = byId.get(d.get("modId"));
                    if (required(d) && other != null && !other.report.ok()) broken.add(d.get("modId"));
                }));
                for (String id : broken) root.report.blockers.add("requires the mod '" + id + "', which could not be converted");
                changed |= !broken.isEmpty();
            }
        }
    }

    // ---- metadata ----

    private boolean describe(Jar root) throws IOException {
        unpack(root, null);
        List<Jar> mods = new ArrayList<>();
        root.each(j -> {
            if (j.toml != null) mods.add(j);
        });
        if (mods.isEmpty()) {
            root.report.blockers.add("neoforge.mods.toml declares no mod");
            return false;
        }
        String range = null, loaderRange = null;
        for (Jar j : mods) {
            for (Map<String, String> dep : j.dependencies()) {
                String versions = dep.getOrDefault("versionRange", "");
                if ("minecraft".equals(dep.get("modId"))) {
                    range = range == null ? versions : range + " " + versions;
                } else if ("neoforge".equals(dep.get("modId"))) {
                    // NeoForge 21.10.x is for Minecraft 1.21.10.
                    Matcher m = Pattern.compile("(2[01])\\.(\\d+)").matcher(versions);
                    if (m.find()) loaderRange = (loaderRange == null ? "" : loaderRange + " ") + "1." + m.group(1) + (m.group(2).equals("0") ? "" : "." + m.group(2));
                }
            }
        }
        List<byte[]> classes = new ArrayList<>();
        root.each(j -> classes.addAll(Converter.classFiles(j.files)));
        root.source = SourceVersion.best(SourceVersion.mentioned(range, loaderRange, root.fileName), classes, v -> {
            try {
                return converter.game(v).mojang().classes();
            } catch (IOException e) {
                return null;
            }
        });
        if (root.source == null) {
            root.report.blockers.add("cannot tell which Minecraft version this NeoForge mod was built for");
            return false;
        }
        root.report.title = root.fileName + ": NeoForge " + root.source + " -> Fabric " + converter.target.version;
        if (!converter.target.version.startsWith(Converter.BUILT_FOR)) {
            root.report.blockers.add("NeoForge mods can only be converted to " + Converter.BUILT_FOR + ", which the NeoForge API layer is built for");
        }
        mods.forEach(NeoPath::unsupported);
        return true;
    }

    /** Works out what a jar is, and does the same for the jars inside it. */
    private void unpack(Jar jar, JsonObject bundled) throws IOException {
        String manifest = new String(jar.files.getOrDefault("META-INF/MANIFEST.MF", new byte[0]), StandardCharsets.UTF_8);
        byte[] toml = jar.files.get("META-INF/neoforge.mods.toml");
        // A jar of this kind is only on the class path, whatever its mods.toml says; the real mod is inside it.
        boolean library = Pattern.compile("(?m)^FMLModType:\\s*(?:GAME)?LIBRARY\\s*$").matcher(manifest).find();
        if (toml != null && !library) {
            jar.toml = Toml.parse(new String(toml, StandardCharsets.UTF_8));
            if (jar.mods().isEmpty()) jar.toml = null;
        }
        if (jar.toml != null) {
            jar.id = jar.mods().get(0).get("modId");
            jar.version = ForgePath.version(jar.files, jar.mods().get(0));
        } else if (bundled != null) {
            JsonObject name = bundled.getAsJsonObject("identifier");
            // Fabric Loom names bundled libraries this way, so a copy in a native mod counts as the same one.
            jar.id = (name.get("group").getAsString() + "_" + name.get("artifact").getAsString()).replace('.', '_').toLowerCase(Locale.ROOT);
            if (jar.id.length() > 64) jar.id = jar.id.substring(0, 50) + Game.hash("SHA-256", jar.id.getBytes(StandardCharsets.UTF_8)).substring(0, 14);
            jar.version = bundled.getAsJsonObject("version").get("artifactVersion").getAsString();
        } else {
            jar.id = ("uc_" + jar.fileName.replaceAll("\\.jar$", "")).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]+", "_");
            if (jar.id.length() > 64) jar.id = jar.id.substring(0, 64);
        }

        byte[] list = jar.files.get("META-INF/jarjar/metadata.json");
        if (list == null) return;
        for (JsonElement e : Converter.json(list).getAsJsonArray("jars")) {
            JsonObject entry = e.getAsJsonObject();
            String path = entry.get("path").getAsString();
            byte[] data = jar.files.remove(path);
            if (data == null) {
                jar.report.blockers.add("should contain " + path + ", but does not");
                continue;
            }
            Jar inner;
            try {
                inner = new Jar(path.substring(path.lastIndexOf('/') + 1), Game.unzip(data), jar.report);
                unpack(inner, entry);
            } catch (ZipException x) {
                jar.report.blockers.add("cannot read the bundled " + path + ": " + x.getMessage());
                continue;
            }
            String fabric = inner.id.replace('_', '-');
            if (inner.toml != null && fabric.startsWith("fabric-") && (converter.providedIds.contains(fabric) || converter.hasFabricApi)) {
                // A port of a Fabric API module, whose original is installed.
                inner.each(j -> replaced.putAll(Converter.infos(j.files)));
                continue;
            }
            jar.nested.put(path, inner);
        }
    }

    private static boolean required(Map<String, String> dep) {
        return "required".equals(dep.getOrDefault("type", "required").toLowerCase(Locale.ROOT)) && !"false".equals(dep.get("mandatory"));
    }

    private static void unsupported(Jar j) {
        String loader = j.toml.root().getOrDefault("modLoader", "javafml");
        // "lowcodefml" is for jars without code of their own.
        if (!Set.of("javafml", "lowcodefml").contains(loader)) j.report.blockers.add("needs the '" + loader + "' language loader");
        if (j.mods().stream().anyMatch(m -> m.containsKey("enumExtensions"))) j.report.blockers.add("enum extensions are not supported");
        byte[] coremods = j.files.get("META-INF/coremods.json");
        if (coremods != null) {
            Converter.json(coremods).entrySet().forEach(e -> j.report.blockers.add("coremod '" + e.getKey() + "' ("
                    + e.getValue().getAsString() + ") rewrites game code with a script; it needs a hand-written mixin"));
        }
    }

    /** Services that plug into NeoForge's loader itself, other than the one the bootstrap calls. */
    private static void services(Jar j) {
        for (String f : j.files.keySet()) {
            if (!f.matches("META-INF/services/(?:net\\.neoforged|cpw\\.mods)\\..*") || f.endsWith(".GraphicsBootstrapper")) continue;
            j.report.blockers.add("plugs into NeoForge's loader as " + f.substring(f.lastIndexOf('.') + 1)
                    + " (" + new String(j.files.get(f), StandardCharsets.UTF_8).strip().replaceAll("\\s+", ", ") + ")");
        }
    }

    // ---- conversion ----

    /** Whether any of the code refers to the game or the loader, so that it has to change. */
    private static boolean concerned(Jar j) {
        return j.toml != null || Converter.classFiles(j.files).stream().anyMatch(c -> {
            String text = new String(c, StandardCharsets.ISO_8859_1);
            return text.contains("net/minecraft/") || text.contains("net/neoforged/") || text.contains("com/mojang/");
        });
    }

    private void convert(String source, List<Jar> roots) throws IOException {
        List<Jar> jars = new ArrayList<>();
        roots.forEach(r -> r.each(jars::add));
        // NeoForge's own classes for this game version, taken as one more bundled library where the layer has gaps.
        NeoCarry carry = converter.neoCarry != null && converter.neoCarry.appliesTo(source) ? converter.neoCarry : null;
        Set<String> carried = new TreeSet<>();
        Jar library = null;
        if (carry != null) {
            List<byte[]> mods = new ArrayList<>();
            jars.forEach(j -> mods.addAll(Converter.classFiles(j.files)));
            carried.addAll(carry.needed(mods));
            if (!carried.isEmpty()) {
                Report own = new Report();
                own.title = "NeoForge " + carry.version;
                library = new Jar("universalcraft-neoforge-" + carry.version + ".jar", carry.library(), own);
                library.id = "universalcraft_neoforge_classes";
                library.version = carry.version;
                library.carried = true;
                jars.add(library);
            }
        }
        Set<String> installed = new TreeSet<>(converter.providedIds);
        jars.forEach(j -> j.mods().forEach(m -> installed.add(m.get("modId"))));
        Map<String, String> versions = new HashMap<>(converter.providedVersions);
        jars.forEach(j -> j.mods().forEach(m -> versions.put(m.get("modId"), ForgePath.version(j.files, m))));
        for (Jar r : roots) {
            if (r.id == null || r.mods().isEmpty()) continue;
            r.report.modId = r.id;
            r.report.modName = r.mods().get(0).getOrDefault("displayName", r.id);
        }
        for (Jar j : jars) {
            services(j);
            for (Map<String, String> dep : j.dependencies()) {
                String other = dep.get("modId");
                if (LOADER_IDS.contains(other)) continue;
                if (required(dep)) j.report.requires.add(other);
                if (required(dep) && !installed.contains(fabricId(other))) {
                    j.report.missingMod(other);
                    continue;
                }
                String needed = dep.getOrDefault("versionRange", ""), found = versions.get(other);
                if (found != null && !found.equals("0.0.0") && !"incompatible".equalsIgnoreCase(dep.get("type"))
                        && !VersionRanges.neoForge(needed, found)) j.report.range(other, needed, found);
            }
        }

        Game from;
        Game.Mojang mojang;
        Rules rules;
        try {
            from = converter.game(source);
            mojang = from.mojang();
            // Rules are written for one target; a target under Mojang's names needs them translated from this version.
            rules = converter.rules(from);
        } catch (IOException e) {
            for (Jar r : roots) {
                r.report.unavailable = true;
                r.report.blockers.add("could not load Minecraft " + source + " to compare against: " + e.getMessage());
            }
            return;
        }
        Game target = converter.target;
        Map<String, ClassInfo> named = new HashMap<>(replaced);
        for (Jar j : jars) named.putAll(Converter.infos(j.files));
        Universe namedUniverse = new Universe(List.of(named, mojang.classes(), new NamedLayer(target.mojang().toIntermediary())));
        Bridge bridge = converter.bridge(from);
        bridge.used.clear();
        List<byte[]> everything = new ArrayList<>();
        for (Jar j : jars) everything.addAll(Converter.classFiles(j.files));
        DataGenParameters datagen = new DataGenParameters(everything);
        for (Jar j : jars) {
            j.out = new LinkedHashMap<>(j.files);
            // Older targets use intermediary names and retain these getters; named targets can be checked per method.
            Set<String> targetShaderGetters = new HashSet<>();
            if (target.named) {
                ClassInfo renderer = target.classes.get("net/minecraft/client/renderer/GameRenderer");
                if (renderer != null) for (String getter : List.of(
                        "getRendertypeEntityCutoutShader", "getRendertypeEntitySolidShader", "getParticleShader")) {
                    if (renderer.methods.containsKey(getter + "()Lcom/mojang/renderpearl/backend/opengl/GlProgram;")) {
                        targetShaderGetters.add(getter);
                    }
                }
            }
            j.adapter = new NeoAdapter(namedUniverse, targetShaderGetters, j.report);
            if (!concerned(j)) continue;
            if (j.toml != null) j.mixins = MixinNames.configs(j.out, j.toml, installed, j.report);
            MixinNames mixins = new MixinNames(from, Converter.classFiles(j.out), namedUniverse::get, j.report);
            Remapper remapper = mixins.remapper();
            j.out.replaceAll((name, data) -> {
                if (!Converter.isClass(name)) return data;
                ClassWriter w = new ClassWriter(0);
                new ClassReader(mixins.prepare(j.adapter.adapt(datagen.strip(data)))).accept(new ClassRemapper(w, remapper), 0);
                return bridge.apply(w.toByteArray());
            });
        }

        List<Jar> changed = jars.stream().filter(NeoPath::concerned).toList();
        // Rules for old versions only apply to mods made for one, and moved mixin hooks must already see them.
        rules.sourceNeoForge(source);
        if (library != null) {
            rules.preferProvidedClasses(carried);
            // Rebind both callers and overrides to the same model/input types. Keep their supplied
            // definitions, rather than emitting another class with that name from the carried API.
            Rules active = rules;
            library.out.keySet().removeIf(file -> {
                if (!file.endsWith(".class")) return false;
                String name = file.substring(0, file.length() - 6);
                if (!Rules.usesTargetClientType(name) || active.classRule(name) == null) return false;
                carried.remove(name);
                return true;
            });
        }
        for (Jar j : changed) j.out.replaceAll((n, d) -> Converter.isClass(n) ? rules.classes(d, target.classes) : d);
        if (library != null && Converter.compare(source, "1.21.2") < 0 && Converter.compare(target.version, "26.4") >= 0) {
            NeoCarry.linkBlockEntityModelData(library.out);
        }
        List<Map<String, byte[]>> profileMaps = changed.stream().map(j -> j.out).toList();
        Set<String> profiles = Converter.compare(target.version, "1.21.9") >= 0 ? GameProfiles.reparent(profileMaps) : Set.of();
        MixinGames games = new MixinGames(from, target, rules.after(bridge, target.classes));
        Universe unlinked = new Universe(List.of(all(jars), target.classes, converter.provided));
        for (Jar j : changed) new MixinRetarget(games, rules, unlinked, true, j.report).apply(j.out, MixinNames.listed(j.out, j.mixins).keySet());
        Universe linked = new Universe(List.of(all(jars), target.classes, converter.provided));
        GameTags tags = GameTags.of(from);
        for (Jar j : changed) {
            rules.used.clear();
            j.out.replaceAll((n, d) -> Converter.isClass(n) ? rules.members(d, linked) : d);
            if (!rules.used.isEmpty()) j.report.warnings.add("translated " + rules.used.size() + " uses of changed game code");
            tags.used.clear();
            j.out.replaceAll((n, d) -> Converter.isClass(n) ? tags.apply(d, linked) : d);
            if (!tags.used.isEmpty()) j.report.warnings.add("reads " + tags.used.size() + " tags whose constants the game no longer has: " + String.join(", ", tags.used));
        }
        if (!profiles.isEmpty()) GameProfiles.adaptUses(profileMaps, profiles, roots.get(0).report);

        for (Jar j : changed) {
            int collapsed = 0;
            for (var e : new ArrayList<>(j.out.entrySet())) {
                if (!Converter.isClass(e.getKey())) continue;
                MethodCollisions.Result result = MethodCollisions.collapse(e.getValue());
                if (result.removed() > 0) {
                    j.out.put(e.getKey(), result.bytes());
                    collapsed += result.removed();
                }
            }
            if (collapsed > 0) j.report.warnings.add("collapsed " + collapsed + " equivalent method overloads after target type remapping");
            int particleTypes = LegacyParticleRenderTypes.adapt(j.out, new Universe(List.of(target.classes)));
            if (particleTypes > 0) j.report.warnings.add("adapted " + particleTypes + " old particle render type implementation(s) to 26.4 render type records");
        }

        Map<String, ClassInfo> own = all(jars);
        Remapper forTarget = ForgePath.chain(byName(mojang.toIntermediary()), bridge);
        Universe closed = new Universe(List.of(own, target.classes, converter.provided));
        Universe before = new Universe(List.of(own, rules.renamed(Converter.bridged(from, bridge, roots.get(0).report), target.classes), converter.provided));
        for (Jar j : changed) {
            int widened = WidenedParameters.adapt(j.out, closed);
            if (widened > 0) j.report.warnings.add("repointed " + widened + " call(s) to game methods that accept a broader type now");
            List<byte[]> classes = Converter.classFiles(j.out);
            if (j == library) {
                // Only the classes the mods can reach are checked and opened.
                classes = new ArrayList<>();
                for (String n : carried) classes.add(j.out.get(n + ".class"));
            }
            access(j, classes, closed, forTarget);
            Universe now = new Universe(List.of(own, ForgeLayerMixins.overlay(j.access.widened()), j.access.widened(), converter.provided));
            j.report.now = now;
            j.report.before = before;
            new Verifier(target, now, before, rules, true, converter.hasFabricApi, j.report).games(games)
                    .verify(classes, MixinNames.listed(j.out, j.mixins));
            ForgePath.libraries(j.report, classes, now, LIBRARY, "net/neoforged/", "NeoForge");
        }
        if (library != null) {
            Report first = roots.get(0).report;
            for (String b : library.report.blockers) first.blockers.add("in NeoForge's own classes: " + b);
            carry.unwired(carried).forEach((name, why) -> first.blockers.add("not wired: " + name + ", " + why));
            first.warnings.add("took " + carried.size() + " missing classes from NeoForge " + carry.version);
            for (Jar r : roots) r.nested.put("META-INF/jarjar/" + library.fileName, library);
        }
        for (Jar r : roots) pack(r, source);
    }

    private static Map<String, ClassInfo> all(List<Jar> jars) {
        Map<String, ClassInfo> out = new HashMap<>();
        for (Jar j : jars) out.putAll(Converter.infos(j.out));
        return out;
    }

    /** Mojang's names to intermediary, also finding a field when, as in access transformers, its type is not given. */
    private static Remapper byName(Names names) {
        Remapper exact = names.remapper(n -> null);
        return new Remapper() {
            @Override
            public String map(String name) {
                return exact.map(name);
            }

            @Override
            public String mapMethodName(String owner, String name, String desc) {
                return exact.mapMethodName(owner, name, desc);
            }

            @Override
            public String mapFieldName(String owner, String name, String desc) {
                if (!desc.isEmpty()) return exact.mapFieldName(owner, name, desc);
                return names.fields.getOrDefault(owner, Map.of()).entrySet().stream().filter(e -> e.getKey().startsWith(name + ":"))
                        .map(Map.Entry::getValue).findFirst().orElse(name);
            }
        };
    }

    private void access(Jar j, List<byte[]> classes, Universe now, Remapper names) {
        j.access = new AccessTransformer(converter.target);
        if (j.toml != null) {
            Set<String> paths = new TreeSet<>();
            for (Map<String, String> t : j.toml.tables("accessTransformers")) if (t.get("file") != null) paths.add(t.get("file"));
            if (paths.isEmpty()) paths.add("META-INF/accesstransformer.cfg");
            for (String path : paths) {
                byte[] file = j.files.get(path);
                if (file != null) j.access.read(new String(file, StandardCharsets.UTF_8), names);
            }
        }
        for (byte[] c : classes) j.access.open(c, now);
        if (!j.access.absent.isEmpty()) {
            j.report.warnings.add(j.access.absent.size() + " access transformer entries name things the game no longer has: "
                    + String.join("; ", j.access.absent));
        }
        if (j.access.isEmpty()) return;
        if (j.access.implied > 0) j.report.warnings.add("opened " + j.access.implied + " more members that NeoForge itself, or the older game, left open");
        j.out.put(j.id + ".accesswidener", j.access.widener().getBytes(StandardCharsets.UTF_8));
    }

    // ---- fabric.mod.json ----

    private void pack(Jar j, String source) throws IOException {
        JsonArray bundled = new JsonArray();
        for (var e : j.nested.entrySet()) {
            pack(e.getValue(), source);
            j.out.put(e.getKey(), Converter.zip(e.getValue().out));
            JsonObject file = new JsonObject();
            file.addProperty("file", e.getKey());
            bundled.add(file);
        }
        JsonObject meta = j.toml == null ? library(j) : meta(j, source);
        if (!bundled.isEmpty()) meta.add("jars", bundled);
        else meta.remove("jars");
        j.out.put("fabric.mod.json", Converter.bytes(meta));
        // Only mods have data packs to update.
        j.out = j.toml == null ? converter.resources(j.out, null) : converter.resources(j.out, source);
        if (j.toml != null || j.carried) T21Data.convert(j.out, source, converter.target.version, j.report); // tinkers21
            NeoDataConditions.convert(j.out, j.report);
            // Ingredients became strings in 1.21.2; smithing_trim gained its required pattern field in 1.21.5.
            if (j.toml != null) {
                boolean oldIngredients = Converter.compare(source, "1.21.2") < 0 && Converter.compare(converter.target.version, "1.21.2") >= 0;
                boolean oldTrimPatterns = OldRecipes.needsTrimPattern(source, converter.target.version);
                if (oldIngredients || oldTrimPatterns) {
                    OldRecipes recipes = new OldRecipes(new java.util.TreeSet<>());
                    if (oldIngredients) recipes.codecIngredients(Converter.compare(source, "1.20.2") >= 0)
                            .fabricConditions(converter.hasFabricApi).fabricIngredients(converter.hasFabricApi)
                            .requireTrimPattern(oldTrimPatterns);
                    else recipes.trimPatternsOnly();
                    recipes.convert(j.out, j.report);
                }
            }
    }

    private static JsonObject library(Jar j) {
        byte[] own = j.files.get("fabric.mod.json");
        if (own != null) return Converter.json(own);
        JsonObject meta = new JsonObject();
        meta.addProperty("schemaVersion", 1);
        meta.addProperty("id", j.id);
        meta.addProperty("version", j.version);
        meta.addProperty("name", j.fileName);
        if (j.access != null && !j.access.isEmpty()) meta.addProperty("accessWidener", j.id + ".accesswidener");
        JsonObject neo = new JsonObject();
        neo.add("bootstrappers", bootstrappers(j));
        Converter.custom(meta).add("universalcraft:neoforge", neo);
        return meta;
    }

    /** Code NeoForge runs before the game opens its window. */
    private static JsonArray bootstrappers(Jar j) {
        JsonArray out = new JsonArray();
        byte[] list = j.files.get("META-INF/services/net.neoforged.neoforgespi.earlywindow.GraphicsBootstrapper");
        if (list != null) new String(list, StandardCharsets.UTF_8).lines().map(l -> l.replaceAll("#.*", "").strip()).filter(l -> !l.isEmpty()).forEach(out::add);
        return out;
    }

    private String fabricId(String id) {
        String dashed = id.replace('_', '-');
        return dashed.startsWith("fabric-") && converter.providedIds.contains(dashed) ? dashed : id;
    }

    private JsonObject meta(Jar j, String source) {
        List<Map<String, String>> declared = j.mods();
        Map<String, String> first = declared.get(0);
        JsonObject meta = new JsonObject();
        meta.addProperty("schemaVersion", 1);
        meta.addProperty("id", j.id);
        meta.addProperty("version", j.version);
        meta.addProperty("name", first.getOrDefault("displayName", j.id));
        meta.addProperty("description", first.getOrDefault("description", "").strip());
        meta.addProperty("environment", "*");
        if (declared.size() > 1) {
            JsonArray provides = new JsonArray();
            declared.stream().skip(1).forEach(t -> provides.add(t.get("modId")));
            meta.add("provides", provides);
        }
        JsonObject depends = new JsonObject(), breaks = new JsonObject();
        depends.addProperty("minecraft", converter.target.version);
        depends.addProperty("universalcraft", "*");
        JsonArray after = new JsonArray();
        Set<String> ids = new TreeSet<>();
        declared.forEach(t -> ids.add(t.get("modId")));
        for (Map<String, String> dep : j.dependencies()) {
            String other = fabricId(dep.get("modId"));
            if (LOADER_IDS.contains(other) || ids.contains(other)) continue;
            String range = other.equals(dep.get("modId")) ? ForgePath.versionRange(dep.getOrDefault("versionRange", "*")) : "*";
            if (required(dep)) depends.addProperty(other, j.report.ranges.containsKey(dep.get("modId")) ? "*" : range);
            else if ("incompatible".equalsIgnoreCase(dep.get("type"))) breaks.addProperty(other, range);
            if (required(dep) || "AFTER".equals(dep.get("ordering"))) after.add(other);
        }
        meta.add("depends", depends);
        if (!breaks.isEmpty()) meta.add("breaks", breaks);
        if (j.access != null && !j.access.isEmpty()) meta.addProperty("accessWidener", j.id + ".accesswidener");
        MixinNames.declare(meta, j.mixins);

        JsonObject neo = new JsonObject();
        JsonArray list = new JsonArray();
        for (Map<String, String> t : declared) {
            JsonObject o = new JsonObject();
            String id = t.get("modId");
            o.addProperty("id", id);
            o.addProperty("name", t.getOrDefault("displayName", id));
            o.addProperty("version", ForgePath.version(j.files, t));
            o.add("classes", j.adapter.modClasses.getOrDefault(id, new JsonArray()));
            list.add(o);
        }
        neo.add("mods", list);
        neo.add("after", after);
        neo.add("subscribers", j.adapter.subscribers);
        neo.add("bootstrappers", bootstrappers(j));
        // Since 1.21.2 items and blocks are told their id by the mod; before, the game worked it out.
        neo.addProperty("legacyIds", Converter.compare(source, "1.21.2") < 0);
        Converter.custom(meta).add("universalcraft:neoforge", neo);
        return meta;
    }

    /**
     * The bundled NeoForge API classes are compiled to intermediary names, but NeoForge mods arrive under Mojang
     * names. Gives the layer's class hierarchy its Mojang names, so inherited game methods can be found through it.
     */
    private static final class NamedLayer extends HashMap<String, ClassInfo> {
        private final Map<String, String> toNamed = new HashMap<>();
        private final Universe classpath = new Universe(List.of());

        NamedLayer(Names toIntermediary) {
            toIntermediary.classes.forEach((named, inter) -> toNamed.put(inter, named));
        }

        @Override
        public ClassInfo get(Object key) {
            if (!(key instanceof String name) || !name.startsWith("net/neoforged/")) return null;
            return computeIfAbsent(name, n -> {
                ClassInfo c = classpath.get(n);
                if (c == null) return null;
                ClassInfo m = new ClassInfo(c.name, c.access, toNamed.getOrDefault(c.superName, c.superName),
                        c.interfaces.stream().map(i -> toNamed.getOrDefault(i, i)).toList());
                m.methods.putAll(c.methods);
                m.fields.putAll(c.fields);
                return m;
            });
        }
    }
}
