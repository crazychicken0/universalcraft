package dev.universalcraft.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * World generation data of older versions in today's format (world26). Two changes are known:
 * <ul>
 * <li>1.20.5 wrote int and float providers inline: {"type": "uniform", "value": {"min_inclusive": 1, ...}} became
 *     {"type": "uniform", "min_inclusive": 1, ...}.</li>
 * <li>26.3 made configured features the features: data/NS/worldgen/configured_feature/ moved to worldgen/feature/, and
 *     the game's own feature types read their settings inline instead of under "config". Types of mods stay as they
 *     were: their old type is converted into a codec that reads "config" (shim W26Feature). Block states in data are
 *     written {"id": ..., "properties": {...}} instead of {"Name": ..., "Properties": {...}}, and the block state provider types lost
 *     their suffix (simple_state_provider is simple).</li>
 * </ul>
 */
public final class WorldgenData {
    private static final Pattern WORLDGEN = Pattern.compile("data/([^/]+)/worldgen/(.+)\\.json");
    private static final Set<String> PROVIDERS = Set.of("uniform", "biased_to_bottom", "very_biased_to_bottom", "clamped",
            "clamped_normal", "trapezoid");
    /** 26.3 renamed the block state provider types. */
    private static final Map<String, String> PROVIDER_TYPES = Map.of("simple_state_provider", "simple", "weighted_state_provider", "weighted",
            "noise_threshold_provider", "noise_threshold", "noise_provider", "noise", "dual_noise_provider", "dual_noise",
            "rotated_block_provider", "rotated", "randomized_int_state_provider", "randomized_int",
            "rule_based_state_provider", "rule_based");
    /** 26.4 renamed the vanilla mixed oak/birch forest placed feature when adding leaf litter. */
    private static final Map<String, String> FEATURE_IDS_26_4 = Map.of(
            "minecraft:trees_birch_and_oak", "minecraft:trees_birch_and_oak_leaf_litter");
    /** 26.4 split the old boat entity types by wood; oak is the old default. */
    private static final Map<String, String> ENTITY_IDS_26_4 = Map.of(
            "minecraft:boat", "minecraft:oak_boat", "minecraft:chest_boat", "minecraft:oak_chest_boat");
    /**
     * biomes26: what the old trees kept below their trunk unless force_dirt was set, the blocks of #minecraft:dirt
     * other than grass and mycelium (TrunkPlacer.isDirt). 26.1 left only dirt, coarse dirt and rooted dirt in the tag;
     * these are the others it had.
     */
    private static final String[] OLD_DIRT = {"minecraft:podzol", "minecraft:moss_block", "minecraft:pale_moss_block", "minecraft:mud",
            "minecraft:muddy_mangrove_roots"};
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private WorldgenData() { }

    /** Converts the world generation files among these in place. */
    static void convert(Map<String, byte[]> files, String source, String target) {
        if (source == null) return;
        for (String name : new ArrayList<>(files.keySet())) {
            Matcher m = WORLDGEN.matcher(name);
            if (!m.matches()) continue;
            String text = new String(files.get(name), StandardCharsets.UTF_8);
            String withoutComments = commentsRemoved(text);
            JsonElement json;
            try {
                json = JsonParser.parseString(withoutComments);
            } catch (RuntimeException e) {
                continue; // not ours to judge; the game reports it as it would have
            }
            String now = path(name, source, target);
            JsonElement out = convert(now, json, source, target);
            if (now.equals(name) && out.equals(json) && withoutComments.equals(text)) continue;
            files.remove(name);
            files.put(now, GSON.toJson(out).getBytes(StandardCharsets.UTF_8));
        }
        if (since(source, target, "26.4")) ensureStructureBiomeTags(files);
    }

    /** Old worldgen JSON accepts comments; 26.4's resource parser does not. Keep comment markers inside strings. */
    private static String commentsRemoved(String source) {
        StringBuilder out = new StringBuilder(source.length());
        boolean string = false, escaped = false, lineComment = false, blockComment = false;
        for (int i = 0; i < source.length(); i++) {
            char c = source.charAt(i), next = i + 1 < source.length() ? source.charAt(i + 1) : '\0';
            if (lineComment) {
                if (c == '\n' || c == '\r') {
                    out.append(c);
                    lineComment = false;
                } else out.append(' ');
                continue;
            }
            if (blockComment) {
                if (c == '*' && next == '/') {
                    out.append("  ");
                    i++;
                    blockComment = false;
                } else out.append(c == '\n' || c == '\r' ? c : ' ');
                continue;
            }
            if (string) {
                out.append(c);
                if (escaped) escaped = false;
                else if (c == '\\') escaped = true;
                else if (c == '"') string = false;
                continue;
            }
            if (c == '"') {
                string = true;
                out.append(c);
            } else if (c == '/' && next == '/') {
                out.append("  ");
                i++;
                lineComment = true;
            } else if (c == '/' && next == '*') {
                out.append("  ");
                i++;
                blockComment = true;
            } else out.append(c);
        }
        return blockComment ? source : out.toString();
    }

    /** Where a data file goes on the target. */
    public static String path(String name, String source, String target) {
        Matcher m = WORLDGEN.matcher(name);
        if (!m.matches() || !since(source, target, "26.3") || !m.group(2).startsWith("configured_feature/")) return name;
        return "data/" + m.group(1) + "/worldgen/feature/" + m.group(2).substring("configured_feature/".length()) + ".json";
    }

    /** One world generation file (by its path on the target) in the target's format. */
    public static JsonElement convert(String path, JsonElement json, String source, String target) {
        JsonElement out = json.deepCopy();
        if (since(source, target, "1.20.5")) out = providers(out);
        if (since(source, target, "26.1")) out = trees(out);
        if (since(source, target, "26.3")) {
            out = states(out);
            out = providerTypes(out);
            out = spawns(out);
            out = carvers(out);
            out = randomOffsets(out);
            if (since(source, target, "26.4")) {
                if (path.contains("/worldgen/structure/")) out = structureSpawns(out);
                out = renamedWorldgenIds(out);
            }
            if (path.contains("/worldgen/feature/") || path.contains("/worldgen/placed_feature/")) out = inline(out);
        }
        return out;
    }

    /** 26.3: a spawn entry's "minCount" and "maxCount" became the int provider "count" (tinkers23). */
    private static JsonElement spawns(JsonElement e) {
        if (e.isJsonArray()) {
            JsonArray out = new JsonArray();
            e.getAsJsonArray().forEach(x -> out.add(spawns(x)));
            return out;
        }
        if (!e.isJsonObject()) return e;
        JsonObject out = new JsonObject();
        e.getAsJsonObject().entrySet().forEach(x -> out.add(x.getKey(), spawns(x.getValue())));
        if (out.has("type") && out.has("weight") && out.has("minCount") && out.has("maxCount")) {
            int min = out.remove("minCount").getAsInt(), max = out.remove("maxCount").getAsInt();
            if (min == max) out.addProperty("count", min);
            else {
                JsonObject count = new JsonObject();
                count.addProperty("type", "minecraft:uniform");
                count.addProperty("min_inclusive", min);
                count.addProperty("max_inclusive", max);
                out.add("count", count);
            }
        }
        return out;
    }

    /** 26.4's weighted structure entries merge the spawner data fields with weight at the same level. */
    private static JsonElement structureSpawns(JsonElement structure) {
        if (!structure.isJsonObject()) return structure;
        JsonObject out = structure.getAsJsonObject().deepCopy();
        JsonElement overrides = out.get("spawn_overrides");
        if (overrides == null || !overrides.isJsonObject()) return out;
        for (var category : overrides.getAsJsonObject().entrySet()) {
            if (!category.getValue().isJsonObject()) continue;
            JsonObject override = category.getValue().getAsJsonObject();
            JsonElement spawns = override.get("spawns");
            if (spawns == null || !spawns.isJsonArray()) continue;
            JsonArray flat = new JsonArray();
            for (JsonElement spawn : spawns.getAsJsonArray()) {
                if (spawn.isJsonObject()) {
                    JsonObject weighted = spawn.getAsJsonObject();
                    JsonElement data = weighted.get("data");
                    if (weighted.has("weight") && data != null && data.isJsonObject()
                            && data.getAsJsonObject().has("type") && data.getAsJsonObject().has("count")) {
                        JsonObject entry = data.getAsJsonObject().deepCopy();
                        entry.add("weight", weighted.get("weight"));
                        flat.add(entry);
                        continue;
                    }
                }
                flat.add(spawn);
            }
            override.add("spawns", flat);
        }
        return out;
    }

    /** Add empty local biome tags for structures whose source jar references but does not ship those tags. */
    private static void ensureStructureBiomeTags(Map<String, byte[]> files) {
        Set<String> missing = new java.util.TreeSet<>();
        Pattern tag = Pattern.compile("#(?:(?<namespace>[a-z0-9_.-]+):)?(?<path>[a-z0-9_./-]+)");
        for (Map.Entry<String, byte[]> entry : files.entrySet()) {
            Matcher m = Pattern.compile("data/([^/]+)/worldgen/structure/.+\\.json").matcher(entry.getKey());
            if (!m.matches()) continue;
            JsonElement json;
            try {
                json = JsonParser.parseString(new String(entry.getValue(), StandardCharsets.UTF_8));
            } catch (RuntimeException ignored) {
                continue;
            }
            JsonElement biomes = json.isJsonObject() ? json.getAsJsonObject().get("biomes") : null;
            if (biomes == null) continue;
            ArrayList<JsonElement> values = new ArrayList<>();
            collectBiomeValues(biomes, values);
            for (JsonElement value : values) {
                if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) continue;
                Matcher reference = tag.matcher(value.getAsString());
                if (!reference.matches()) continue;
                String namespace = reference.group("namespace") == null ? m.group(1) : reference.group("namespace");
                if (!namespace.equals(m.group(1))) continue;
                String path = "data/" + namespace + "/tags/worldgen/biome/" + reference.group("path") + ".json";
                if (!files.containsKey(path)) missing.add(path);
            }
        }
        byte[] emptyTag = "{\n  \"replace\": false,\n  \"values\": []\n}".getBytes(StandardCharsets.UTF_8);
        for (String path : missing) files.putIfAbsent(path, emptyTag);
    }

    private static void collectBiomeValues(JsonElement element, List<JsonElement> values) {
        if (element.isJsonArray()) element.getAsJsonArray().forEach(value -> collectBiomeValues(value, values));
        else values.add(element);
    }

    private static boolean since(String source, String target, String version) {
        return Converter.compare(source, version) < 0 && Converter.compare(target, version) >= 0;
    }

    private static boolean vanilla(String type) {
        return !type.contains(":") || type.startsWith("minecraft:");
    }

    private static String type(JsonObject o) {
        return o.has("type") && o.get("type").isJsonPrimitive() ? o.get("type").getAsString() : null;
    }

    /** {"type": "uniform", "value": {...}} to {"type": "uniform", ...}. */
    private static JsonElement providers(JsonElement e) {
        return walk(e, o -> {
            String type = type(o);
            if (type == null || o.size() != 2 || !o.has("value") || !o.get("value").isJsonObject()) return o;
            if (!vanilla(type) || !PROVIDERS.contains(type.substring(type.indexOf(':') + 1))) return o;
            JsonObject flat = new JsonObject();
            flat.add("type", o.get("type"));
            o.getAsJsonObject("value").entrySet().forEach(v -> flat.add(v.getKey(), v.getValue()));
            return flat;
        });
    }

    /** {"type": "simple_state_provider", ...} to {"type": "minecraft:simple", ...}. */
    private static JsonElement providerTypes(JsonElement e) {
        return walk(e, o -> {
            String type = type(o);
            String now = type == null || !vanilla(type) ? null : PROVIDER_TYPES.get(type.substring(type.indexOf(':') + 1));
            if (now == null) return o;
            JsonObject renamed = new JsonObject();
            o.entrySet().forEach(v -> renamed.add(v.getKey(), v.getKey().equals("type") ? new com.google.gson.JsonPrimitive("minecraft:" + now) : v.getValue()));
            return renamed;
        });
    }

    /** {"Name": ..., "Properties": {...}} to {"id": ..., "properties": {...}}. */
    private static JsonElement states(JsonElement e) {
        return walk(e, o -> {
            if (!o.has("Name") || !o.get("Name").isJsonPrimitive() || o.size() > 2 || o.size() == 2 && !o.has("Properties")) return o;
            JsonObject state = new JsonObject();
            state.add("id", o.get("Name"));
            if (o.has("Properties")) state.add("properties", o.get("Properties"));
            return state;
        });
    }

    /** A configured feature of a game type, {"type": ..., "config": {...}}, to {"type": ..., ...}. */
    private static JsonElement inline(JsonElement e) {
        return walk(e, o -> {
            String type = type(o);
            if (type == null || o.size() != 2 || !o.has("config") || !o.get("config").isJsonObject() || !vanilla(type)) return o;
            JsonObject flat = new JsonObject();
            flat.add("type", o.get("type"));
            o.getAsJsonObject("config").entrySet().forEach(v -> flat.add(v.getKey(), v.getValue()));
            return flat;
        });
    }

    /** 26.3: biome carvers are a flat list; the older map grouped them by the air/liquid generation step. */
    private static JsonElement carvers(JsonElement e) {
        if (e.isJsonArray()) {
            JsonArray out = new JsonArray();
            e.getAsJsonArray().forEach(x -> out.add(carvers(x)));
            return out;
        }
        if (!e.isJsonObject()) return e;
        JsonObject out = new JsonObject();
        e.getAsJsonObject().entrySet().forEach(x -> {
            if (x.getKey().equals("carvers") && x.getValue().isJsonObject()) {
                JsonArray flat = new JsonArray();
                x.getValue().getAsJsonObject().entrySet().forEach(step -> {
                    if (step.getValue().isJsonArray()) step.getValue().getAsJsonArray().forEach(flat::add);
                });
                out.add(x.getKey(), flat);
            } else out.add(x.getKey(), carvers(x.getValue()));
        });
        return out;
    }

    /** 26.3: random_offset became offset, whose axes take the int providers the spreads were: a plain number is that very offset. */
    private static JsonElement randomOffsets(JsonElement e) {
        return walk(e, o -> {
            String type = type(o);
            if (!"minecraft:random_offset".equals(type) && !"random_offset".equals(type) || !o.has("xz_spread") || !o.has("y_spread")) return o;
            JsonObject out = new JsonObject();
            out.addProperty("type", "minecraft:offset");
            out.add("x", o.get("xz_spread"));
            out.add("y", o.get("y_spread"));
            out.add("z", o.get("xz_spread").deepCopy());
            return out;
        });
    }

    private static JsonElement renamedWorldgenIds(JsonElement e) {
        if (e.isJsonArray()) {
            JsonArray out = new JsonArray();
            e.getAsJsonArray().forEach(x -> out.add(renamedWorldgenIds(x)));
            return out;
        }
        if (e.isJsonObject()) {
            JsonObject out = new JsonObject();
            e.getAsJsonObject().entrySet().forEach(x -> out.add(x.getKey(), renamedWorldgenIds(x.getValue())));
            return out;
        }
        if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isString()) {
            String id = e.getAsString();
            String replacement = FEATURE_IDS_26_4.getOrDefault(id, ENTITY_IDS_26_4.get(id));
            if (replacement != null) return new com.google.gson.JsonPrimitive(replacement);
        }
        return e;
    }

    /**
     * biomes26: 26.1 replaced a tree's dirt_provider and force_dirt with below_trunk_provider. The old trunk placers
     * set the dirt provider's block below the trunk always with force_dirt, otherwise only where the block was not
     * already dirt (TrunkPlacer.setDirtAt): a rule-based provider that answers nothing there.
     */
    private static JsonElement trees(JsonElement e) {
        return walk(e, o -> {
            String type = type(o);
            if (type == null || !vanilla(type) || !type.substring(type.indexOf(':') + 1).equals("tree")) return o;
            if (o.has("config") && o.get("config").isJsonObject()) {
                JsonObject out = o.deepCopy();
                out.add("config", belowTrunk(o.getAsJsonObject("config")));
                return out;
            }
            return belowTrunk(o);
        });
    }

    private static JsonObject belowTrunk(JsonObject tree) {
        if (!tree.has("dirt_provider") || tree.has("below_trunk_provider")) return tree;
        JsonElement dirt = tree.get("dirt_provider");
        JsonElement force = tree.get("force_dirt");
        boolean always = force != null && force.isJsonPrimitive() && force.getAsBoolean();
        JsonObject out = new JsonObject();
        for (Map.Entry<String, JsonElement> x : tree.entrySet()) {
            if (!x.getKey().equals("dirt_provider") && !x.getKey().equals("force_dirt")) out.add(x.getKey(), x.getValue());
        }
        if (always) {
            out.add("below_trunk_provider", dirt);
            return out;
        }
        JsonArray blocks = new JsonArray();
        for (String b : OLD_DIRT) blocks.add(b);
        JsonObject tag = new JsonObject();
        tag.addProperty("type", "minecraft:matching_block_tag");
        tag.addProperty("tag", "minecraft:dirt");
        JsonObject others = new JsonObject();
        others.addProperty("type", "minecraft:matching_blocks");
        others.add("blocks", blocks);
        JsonArray either = new JsonArray();
        either.add(tag);
        either.add(others);
        JsonObject any = new JsonObject();
        any.addProperty("type", "minecraft:any_of");
        any.add("predicates", either);
        JsonObject not = new JsonObject();
        not.addProperty("type", "minecraft:not");
        not.add("predicate", any);
        JsonObject rule = new JsonObject();
        rule.add("if_true", not);
        rule.add("then", dirt);
        JsonArray rules = new JsonArray();
        rules.add(rule);
        JsonObject provider = new JsonObject();
        provider.addProperty("type", "minecraft:rule_based_state_provider");
        provider.add("rules", rules);
        out.add("below_trunk_provider", provider);
        return out;
    }

    /** Applies the change to every object, innermost first. */
    private static JsonElement walk(JsonElement e, java.util.function.UnaryOperator<JsonObject> change) {
        if (e.isJsonArray()) {
            JsonArray out = new JsonArray();
            for (JsonElement x : e.getAsJsonArray()) out.add(walk(x, change));
            return out;
        }
        if (!e.isJsonObject()) return e;
        JsonObject out = new JsonObject();
        for (Map.Entry<String, JsonElement> x : e.getAsJsonObject().entrySet()) out.add(x.getKey(), walk(x.getValue(), change));
        return change.apply(out);
    }
}
