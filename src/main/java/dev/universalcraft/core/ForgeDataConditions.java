package dev.universalcraft.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * Moves Forge's data-loading conditions into recipe wrappers or Fabric API's "fabric:load_conditions". Recipe
 * registry entries must always decode so that a false condition can bind an inert recipe to the reserved key.
 */
final class ForgeDataConditions {
    static final String FABRIC_KEY = "fabric:load_conditions";
    static final String DEPENDENCY = "fabric-resource-conditions-api-v1";

    private ForgeDataConditions() {
    }

    /** An advancement condition becomes a Fabric resource condition. */
    static void wrapTop(JsonObject file) {
        JsonObject condition = new JsonObject();
        condition.addProperty("condition", "universalcraft:forge");
        condition.add("conditions", file.remove("conditions"));
        add(file, condition);
    }

    /** Recipe registry entries must always decode so a false Forge condition can bind an inert recipe to its key. */
    static void wrapRecipe(JsonObject file) {
        JsonElement conditions = file.remove("conditions");
        JsonObject entry = new JsonObject();
        entry.add("conditions", conditions);
        JsonObject recipe = file.deepCopy();
        recipe.remove(FABRIC_KEY);
        entry.add("recipe", recipe);
        file.addProperty("type", "forge:conditional");
        file.add("recipes", new JsonArray());
        file.getAsJsonArray("recipes").add(entry);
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
