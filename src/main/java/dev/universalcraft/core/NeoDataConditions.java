package dev.universalcraft.core;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * NeoForge leaves a data file out unless its {@code neoforge:conditions} hold, which is how a mod ships recipes for mods
 * that may not be there. Their translated forms join any existing Fabric {@code fabric:load_conditions}.
 */
final class NeoDataConditions {
    private static final String KEY = "neoforge:conditions", FABRIC_KEY = "fabric:load_conditions";

    /**
     * A data pack of the mod may block the game's own recipes to put its versions in their place. Since recipes became a
     * registry that advancements point into, a world with one of those missing does not load, so they are left in: both
     * versions can then be crafted.
     */
    static void keepVanillaRecipes(Map<String, byte[]> files, Report report) {
        for (String name : new ArrayList<>(files.keySet())) {
            if (!name.equals("pack.mcmeta") && !name.endsWith("/pack.mcmeta")) continue;
            try {
                JsonObject meta = JsonParser.parseString(new String(files.get(name), StandardCharsets.UTF_8)).getAsJsonObject();
                if (!meta.has("filter")) continue;
                JsonArray blocked = meta.getAsJsonObject("filter").getAsJsonArray("block"), kept = new JsonArray();
                for (JsonElement one : blocked) {
                    JsonObject entry = one.getAsJsonObject();
                    // A missing namespace or path is a pattern that takes everything, recipes with it.
                    boolean vanilla = !entry.has("namespace") || "minecraft".matches(entry.get("namespace").getAsString());
                    if (!(vanilla && entry.has("path") && entry.get("path").getAsString().startsWith("recipe"))) kept.add(entry);
                }
                if (kept.size() == blocked.size()) continue;
                if (kept.isEmpty()) meta.remove("filter");
                else meta.getAsJsonObject("filter").add("block", kept);
                files.put(name, new GsonBuilder().setPrettyPrinting().create().toJson(meta).getBytes(StandardCharsets.UTF_8));
                report.warnings.add(name + ": the game's own recipes it blocks are kept");
            } catch (RuntimeException e) { // not a pack description this can read
                report.warnings.add(name + " could not be read: " + e.getMessage());
            }
        }
    }
    static void convert(Map<String, byte[]> files, Report report) {
        keepVanillaRecipes(files, report);
        Set<String> unknown = new TreeSet<>(), unread = new TreeSet<>();
        for (String name : new ArrayList<>(files.keySet())) {
            if (!name.startsWith("data/") || !name.endsWith(".json")) continue;
            String text = new String(files.get(name), StandardCharsets.UTF_8);
            if (!text.contains(KEY) && !text.contains(FABRIC_KEY)) continue;
            try {
                JsonObject file = JsonParser.parseString(text).getAsJsonObject();
                if (!file.has(KEY) && !file.has(FABRIC_KEY)) continue;
                JsonArray all = new JsonArray();
                JsonArray convertedNeo = new JsonArray();
                Set<String> unsupported = new TreeSet<>();
                JsonElement neo = file.get(KEY);
                if (neo != null) {
                    JsonArray translated = neo.isJsonArray() ? neo.getAsJsonArray() : list(neo);
                    for (JsonElement one : translated) {
                        JsonElement converted = translate(one.getAsJsonObject(), unknown, unsupported);
                        if (converted != null && !convertedNeo.contains(converted)) convertedNeo.add(converted);
                    }
                }
                file.remove(KEY);
                JsonElement existing = file.get(FABRIC_KEY);
                if (existing != null) addExistingFabricConditions(all, existing, unsupported);
                for (JsonElement condition : convertedNeo) if (!all.contains(condition)) all.add(condition);
                if (all.size() > 0) file.add(FABRIC_KEY, all);
                else file.remove(FABRIC_KEY);
                files.put(name, new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(file)
                        .getBytes(StandardCharsets.UTF_8));
                if (!unsupported.isEmpty()) unread.add(name);
            } catch (RuntimeException e) { // another shape, or a condition of the mod's own
                try {
                    JsonObject file = JsonParser.parseString(text).getAsJsonObject();
                    file.remove(KEY);
                    JsonElement existing = file.get(FABRIC_KEY);
                    if (existing != null) {
                        JsonArray kept = new JsonArray();
                        addExistingFabricConditions(kept, existing, Set.of());
                        file.add(FABRIC_KEY, kept);
                    }
                    files.put(name, new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(file)
                            .getBytes(StandardCharsets.UTF_8));
                } catch (RuntimeException ignored) {
                    // Preserve malformed input for the game's data loader.
                }
                unread.add(name);
            }
        }
        if (report != null && !unread.isEmpty()) report.warnings.add(unread.size() + " data files had NeoForge load conditions that could not be translated; "
                + "those conditions were dropped and existing Fabric conditions were kept except for matching unsupported copies"
                + (unknown.isEmpty() ? "" : " (no translation for " + String.join(", ", unknown) + ")") + ": " + String.join(", ", unread));
    }

    private static JsonObject translate(JsonObject in, Set<String> unknown, Set<String> unsupported) {
        String type = in.get("type").getAsString();
        return switch (type) {
            case "neoforge:mod_loaded" -> of("fabric:all_mods_loaded", "values", list(in.get("modid")));
            case "neoforge:not" -> {
                JsonObject value = translate(in.getAsJsonObject("value"), unknown, unsupported);
                yield value == null ? null : of("fabric:not", "value", value);
            }
            case "neoforge:and", "neoforge:or" -> {
                JsonArray values = new JsonArray();
                for (JsonElement v : in.getAsJsonArray("values")) {
                    JsonObject translated = translate(v.getAsJsonObject(), unknown, unsupported);
                    if (translated == null) yield null;
                    values.add(translated);
                }
                yield of(type.replace("neoforge:", "fabric:"), "values", values);
            }
            case "neoforge:tag_empty" -> of("fabric:not", "value", of("fabric:tags_populated", "values", list(in.get("tag"))));
            case "neoforge:item_exists" -> {
                JsonObject o = of("fabric:registry_contains", "values", list(in.get("item")));
                o.addProperty("registry", "minecraft:item");
                yield o;
            }
            case "neoforge:true" -> of("fabric:true", null, null);
            case "neoforge:false" -> of("fabric:not", "value", of("fabric:true", null, null));
            default -> {
                unknown.add(type);
                unsupported.add(type);
                yield null;
            }
        };
    }

    private static JsonArray list(JsonElement one) {
        JsonArray out = new JsonArray();
        out.add(one);
        return out;
    }

    /** Fabric's historical single-mod condition is accepted by some mod loaders but not Fabric API's resource codec. */
    private static JsonElement normalizeFabric(JsonElement element) {
        if (!element.isJsonObject()) return element.deepCopy();
        JsonObject condition = element.getAsJsonObject().deepCopy();
        if (!condition.has("condition") && condition.has("type") && condition.get("type").isJsonPrimitive()) {
            condition.add("condition", condition.remove("type"));
        }
        String type = condition.has("condition") && condition.get("condition").isJsonPrimitive()
                ? condition.get("condition").getAsString() : "";
        if ("fabric:mod_loaded".equals(type)) {
            JsonElement mod = condition.remove("modid");
            if (mod != null) {
                condition.addProperty("condition", "fabric:all_mods_loaded");
                condition.add("values", list(mod));
            }
        } else if ("fabric:tag_empty".equals(type)) {
            JsonElement tag = condition.remove("tag");
            if (tag != null) {
                JsonObject populated = of("fabric:tags_populated", "values", list(tag));
                condition = of("fabric:not", "value", populated);
            }
        } else if ("fabric:not".equals(type) && condition.has("value")) {
            condition.add("value", normalizeFabric(condition.get("value")));
        } else if (("fabric:and".equals(type) || "fabric:or".equals(type)) && condition.has("values")
                && condition.get("values").isJsonArray()) {
            JsonArray values = new JsonArray();
            for (JsonElement value : condition.getAsJsonArray("values")) values.add(normalizeFabric(value));
            condition.add("values", values);
        }
        return condition;
    }

    private static void addExistingFabricConditions(JsonArray all, JsonElement existing, Set<String> unsupported) {
        if (existing.isJsonArray()) {
            for (JsonElement condition : existing.getAsJsonArray()) addExistingFabricCondition(all, condition, unsupported);
        } else if (existing.isJsonObject()) addExistingFabricCondition(all, existing, unsupported);
        else throw new IllegalArgumentException("fabric:load_conditions is not an object or array");
    }

    private static void addExistingFabricCondition(JsonArray all, JsonElement condition, Set<String> unsupported) {
        if (containsUnsupportedFabricCondition(condition, unsupported)) return;
        JsonElement normalized = normalizeFabric(condition);
        if (!all.contains(normalized)) all.add(normalized);
    }

    private static boolean containsUnsupportedFabricCondition(JsonElement element, Set<String> unsupported) {
        if (element.isJsonObject()) {
            JsonObject object = element.getAsJsonObject();
            JsonElement type = object.get("condition");
            if (type == null) type = object.get("type");
            if (type != null && type.isJsonPrimitive() && unsupported.contains(type.getAsString())) return true;
            for (var entry : object.entrySet()) if (containsUnsupportedFabricCondition(entry.getValue(), unsupported)) return true;
        } else if (element.isJsonArray()) {
            for (JsonElement value : element.getAsJsonArray()) if (containsUnsupportedFabricCondition(value, unsupported)) return true;
        }
        return false;
    }

    private static JsonObject of(String condition, String key, JsonElement value) {
        JsonObject o = new JsonObject();
        o.addProperty("condition", condition);
        if (key != null) o.add(key, value);
        return o;
    }
}
