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
 * that may not be there. The same conditions are written as Fabric's {@code fabric:load_conditions}.
 */
final class NeoDataConditions {
    private static final String KEY = "neoforge:conditions", FABRIC_KEY = "fabric:load_conditions";

    static void convert(Map<String, byte[]> files, Report report) {
        Set<String> unknown = new TreeSet<>(), unread = new TreeSet<>();
        for (String name : new ArrayList<>(files.keySet())) {
            if (!name.startsWith("data/") || !name.endsWith(".json")) continue;
            String text = new String(files.get(name), StandardCharsets.UTF_8);
            if (!text.contains(KEY)) continue;
            try {
                JsonObject file = JsonParser.parseString(text).getAsJsonObject();
                if (!file.has(KEY) || file.has(FABRIC_KEY)) continue;
                JsonArray all = new JsonArray();
                for (JsonElement one : file.getAsJsonArray(KEY)) all.add(translate(one.getAsJsonObject(), unknown));
                file.remove(KEY);
                if (all.size() > 0) file.add(FABRIC_KEY, all);
                files.put(name, new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(file)
                        .getBytes(StandardCharsets.UTF_8));
            } catch (RuntimeException e) { // another shape, or a condition of the mod's own: the whole file stays as written
                unread.add(name);
            }
        }
        if (report != null && !unread.isEmpty()) report.warnings.add(unread.size() + " data files keep their NeoForge load conditions untranslated, "
                + "so they load without any condition applied, those that could be translated included"
                + (unknown.isEmpty() ? "" : " (no translation for " + String.join(", ", unknown) + ")") + ": " + String.join(", ", unread));
    }

    private static JsonObject translate(JsonObject in, Set<String> unknown) {
        String type = in.get("type").getAsString();
        return switch (type) {
            case "neoforge:mod_loaded" -> of("fabric:all_mods_loaded", "values", list(in.get("modid")));
            case "neoforge:not" -> of("fabric:not", "value", translate(in.getAsJsonObject("value"), unknown));
            case "neoforge:and", "neoforge:or" -> {
                JsonArray values = new JsonArray();
                for (JsonElement v : in.getAsJsonArray("values")) values.add(translate(v.getAsJsonObject(), unknown));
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
                throw new IllegalArgumentException(type);
            }
        };
    }

    private static JsonArray list(JsonElement one) {
        JsonArray out = new JsonArray();
        out.add(one);
        return out;
    }

    private static JsonObject of(String condition, String key, JsonElement value) {
        JsonObject o = new JsonObject();
        o.addProperty("condition", condition);
        if (key != null) o.add(key, value);
        return o;
    }
}
