package dev.universalcraft.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Map;

/** Converts optional-mod metadata used by data resource codecs into Fabric's resource load conditions. */
final class ResourceConditions {
    private static final String FABRIC_KEY = "fabric:load_conditions";

    private ResourceConditions() { }

    static void convert(Map<String, byte[]> files) {
        for (String name : new ArrayList<>(files.keySet())) {
            if (!name.startsWith("data/") || !name.endsWith(".json")) continue;
            String text = new String(files.get(name), StandardCharsets.UTF_8);
            if (!text.contains("\"from_mod\"")) continue;
            try {
                JsonObject file = Converter.json(files.get(name));
                if (!file.has("from_mod") || !file.get("from_mod").isJsonPrimitive()
                        || !file.get("from_mod").getAsJsonPrimitive().isString()) continue;
                JsonArray conditions = new JsonArray();
                JsonElement existing = file.remove(FABRIC_KEY);
                if (existing != null) {
                    if (existing.isJsonArray()) conditions.addAll(existing.getAsJsonArray());
                    else if (existing.isJsonObject()) conditions.add(existing);
                    else continue;
                }
                JsonObject condition = new JsonObject();
                condition.addProperty("condition", "fabric:all_mods_loaded");
                JsonArray values = new JsonArray();
                values.add(file.remove("from_mod").getAsString());
                condition.add("values", values);
                conditions.add(condition);
                file.add(FABRIC_KEY, conditions);
                files.put(name, Converter.bytes(file));
            } catch (RuntimeException ignored) {
                // Leave malformed resource input for its normal data-load error.
            }
        }
    }
}
