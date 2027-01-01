package dev.universalcraft.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * A mod converted although it has problems (--force, "Load Anyway"): one mixin the game refuses stops the whole game,
 * long before the part of the mod it belongs to is used. So what MixinVerifier found broken is left out of the jar,
 * as little as possible at a time, and every such part is named in the report.
 */
final class ForcedMixins {
    enum Fix {
        /** A shadow or target is gone: the mixin's code cannot work. */
        MIXIN,
        /** An accessor, or a handler that no longer fits what it hooks. */
        METHOD,
        /** A hook that finds its place no more; an injector's other hooks may still work. */
        OPTIONAL
    }

    private ForcedMixins() { }

    static void apply(Map<String, byte[]> files, Report report) throws IOException {
        if (report.broken.isEmpty()) return;
        Map<String, String> done = new TreeMap<>();
        strip(files, report.broken, done);
        done.values().forEach(report.warnings::add);
    }

    /**
     * In a forced mod, a hook that finds no place in the game is skipped instead of stopping it: what is checked before
     * conversion cannot see every point inside a method.
     */
    static void optional(Map<String, byte[]> files, Report report) throws IOException {
        if (relax(files) > 0) {
            report.warnings.add("its mixin hooks that find no place are skipped rather than stopping the game; what they change is then missing");
        }
    }

    /** Fabric's place for bundled jars, or NeoForge's, which a converted NeoForge mod keeps. */
    private static boolean nestedJar(String name) {
        return (name.startsWith("META-INF/jars/") || name.startsWith("META-INF/jarjar/")) && name.endsWith(".jar");
    }

    private static int relax(Map<String, byte[]> files) throws IOException {
        int relaxed = 0;
        for (String name : new ArrayList<>(files.keySet())) {
            if (nestedJar(name)) {
                Map<String, byte[]> inner = Game.unzip(files.get(name));
                int found = relax(inner);
                if (found > 0) files.put(name, Converter.zip(inner));
                relaxed += found;
            }
            if (!Converter.isClass(name) || !new String(files.get(name), StandardCharsets.ISO_8859_1).contains("org/spongepowered/asm/mixin/Mixin;")) {
                continue;
            }
            ClassNode c = new ClassNode();
            new ClassReader(files.get(name)).accept(c, 0);
            List<AnnotationNode> hooks = c.methods.stream().flatMap(m -> Verifier.annotations(m).stream()).filter(Mixins::injector).toList();
            if (hooks.isEmpty()) continue;
            for (AnnotationNode a : hooks) {
                set(a, "require", 0);
                set(a, "expect", 0);
            }
            relaxGroups(c);
            ClassWriter w = new ClassWriter(0);
            c.accept(w);
            files.put(name, w.toByteArray());
            relaxed += hooks.size();
        }
        return relaxed;
    }

    private static void strip(Map<String, byte[]> files, Map<String, Map<String, Fix>> broken, Map<String, String> done) throws IOException {
        for (String name : new ArrayList<>(files.keySet())) {
            if (nestedJar(name)) {
                Map<String, byte[]> inner = Game.unzip(files.get(name));
                int before = done.size();
                strip(inner, broken, done);
                if (done.size() > before) files.put(name, Converter.zip(inner));
            }
        }
        broken.forEach((mixin, members) -> {
            byte[] data = files.get(mixin + ".class");
            if (data == null) return;
            if (members.containsValue(Fix.MIXIN)) {
                done.put(mixin, "left out, since the game would not start with it: mixin " + mixin);
                return;
            }
            ClassNode c = new ClassNode();
            new ClassReader(data).accept(c, 0);
            members.forEach((member, fix) -> {
                if (fix == Fix.METHOD) {
                    if (c.methods.removeIf(m -> (m.name + m.desc).equals(member))) {
                        done.put(mixin + "." + member, "left out, since the game would not start with it: " + mixin + "." + member);
                    }
                    return;
                }
                c.methods.stream().filter(m -> (m.name + m.desc).equals(member)).flatMap(m -> Verifier.annotations(m).stream())
                        .filter(Mixins::injector).forEach(a -> {
                            set(a, "require", 0);
                            set(a, "expect", 0);
                            done.put(mixin + "." + member, "made optional, since the game would not start with it: " + mixin + "." + member);
                        });
            });
            relaxGroups(c);
            ClassWriter w = new ClassWriter(0);
            c.accept(w);
            files.put(mixin + ".class", w.toByteArray());
        });
        configs(files, broken);
    }

    private static void set(AnnotationNode a, String key, Object value) {
        if (a.values == null) a.values = new ArrayList<>();
        for (int i = 0; i < a.values.size(); i += 2) {
            if (a.values.get(i).equals(key)) {
                a.values.set(i + 1, value);
                return;
            }
        }
        a.values.add(key);
        a.values.add(value);
    }

    /** A group with only optional hooks cannot keep its original minimum or Mixin still rejects the class. */
    private static void relaxGroups(ClassNode c) {
        Map<String, Boolean> optional = new TreeMap<>();
        for (var method : c.methods) {
            List<AnnotationNode> hooks = Verifier.annotations(method).stream().filter(Mixins::injector).toList();
            for (AnnotationNode group : Verifier.annotations(method).stream()
                    .filter(a -> a.desc.equals(Mixins.MIXIN + "injection/Group;")).toList()) {
                Object name = Verifier.value(group, "name");
                if (!(name instanceof String id) || id.isBlank()) continue;
                boolean relaxed = !hooks.isEmpty() && hooks.stream().allMatch(a -> Integer.valueOf(0).equals(Verifier.value(a, "require")));
                optional.merge(id, relaxed, (left, right) -> left && right);
            }
        }
        for (var method : c.methods) {
            for (AnnotationNode group : Verifier.annotations(method).stream()
                    .filter(a -> a.desc.equals(Mixins.MIXIN + "injection/Group;")).toList()) {
                Object name = Verifier.value(group, "name");
                if (name instanceof String id && Boolean.TRUE.equals(optional.get(id))) {
                    if (method.visibleAnnotations != null) method.visibleAnnotations.remove(group);
                    if (method.invisibleAnnotations != null) method.invisibleAnnotations.remove(group);
                }
            }
        }
    }

    /** Takes the mixins that are left out off the lists of the configs that name them. */
    private static void configs(Map<String, byte[]> files, Map<String, Map<String, Fix>> broken) {
        byte[] meta = files.get("fabric.mod.json");
        if (meta == null) return;
        JsonElement listed = Converter.json(meta).get("mixins");
        if (listed == null || !listed.isJsonArray()) return;
        for (JsonElement e : listed.getAsJsonArray()) {
            String file = e.isJsonObject() ? e.getAsJsonObject().get("config").getAsString() : e.getAsString();
            if (!files.containsKey(file)) continue;
            JsonObject config = Converter.json(files.get(file));
            String pkg = config.has("package") ? config.get("package").getAsString().replace('.', '/') + "/" : "";
            boolean changed = false;
            for (String side : List.of("mixins", "client", "server")) {
                if (!config.has(side) || !config.get(side).isJsonArray()) continue;
                JsonArray kept = new JsonArray();
                for (JsonElement m : config.getAsJsonArray(side)) {
                    Map<String, Fix> members = broken.get(pkg + m.getAsString().replace('.', '/'));
                    if (members != null && members.containsValue(Fix.MIXIN)) changed = true;
                    else kept.add(m);
                }
                config.add(side, kept);
            }
            if (changed) files.put(file, config.toString().getBytes(StandardCharsets.UTF_8));
        }
    }
}
