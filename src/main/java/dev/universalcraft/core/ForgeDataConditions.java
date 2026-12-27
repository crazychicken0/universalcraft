package dev.universalcraft.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * Moves Forge's data-loading conditions to Fabric API's "fabric:load_conditions", where UniversalCraft's condition
 * types (dev.universalcraft.forge.ForgeConditionHooks) test them with Forge's condition serializers while the data
 * pack loads. Forge reads top-level "conditions" in recipes and advancements, and "forge:conditional" recipes.
 */
final class ForgeDataConditions {
    static final String FABRIC_KEY = "fabric:load_conditions";
    static final String DEPENDENCY = "fabric-resource-conditions-api-v1";

    private ForgeDataConditions() {
    }

    /** {"conditions": [...], ...} becomes {"fabric:load_conditions": {"condition": "universalcraft:forge", ...}, ...}. */
    static void wrapTop(JsonObject file) {
        JsonObject condition = new JsonObject();
        condition.addProperty("condition", "universalcraft:forge");
        condition.add("conditions", file.remove("conditions"));
        add(file, condition);
    }

    /** A forge:conditional recipe loads only when one of its entries' conditions passes; its serializer picks that one. */
    static void guardConditional(JsonObject file) {
        JsonArray alternatives = new JsonArray();
        for (JsonElement entry : file.getAsJsonArray("recipes")) {
            JsonObject o = entry.getAsJsonObject();
            alternatives.add(o.has("conditions") ? o.get("conditions") : new JsonArray());
        }
        JsonObject condition = new JsonObject();
        condition.addProperty("condition", "universalcraft:forge_any");
        condition.add("alternatives", alternatives);
        add(file, condition);
    }

    private static void add(JsonObject file, JsonObject condition) {
        JsonElement old = file.remove(FABRIC_KEY);
        if (old == null) {
            file.add(FABRIC_KEY, condition);
            return;
        }
        JsonArray all = new JsonArray();
        if (old.isJsonArray()) all.addAll(old.getAsJsonArray());
        else all.add(old);
        all.add(condition);
        file.add(FABRIC_KEY, all);
    }
}
