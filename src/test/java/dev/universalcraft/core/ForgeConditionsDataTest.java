package dev.universalcraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

class ForgeConditionsDataTest {
    private static JsonObject parse(String json) {
        return Converter.json(json.getBytes(StandardCharsets.UTF_8));
    }

    private static Map<String, byte[]> files(String path, String json) {
        Map<String, byte[]> files = new HashMap<>();
        files.put(path, json.getBytes(StandardCharsets.UTF_8));
        return files;
    }

    @Test
    void unknownModConditionSkipsOnlyItsForgeConditionalResource() {
        assertFalse(dev.universalcraft.forge.ForgeConditions.test(
                JsonParser.parseString("[{\"type\":\"supplementaries:flag\",\"flag\":\"awning\"}]"),
                net.minecraftforge.common.crafting.conditions.ICondition.IContext.EMPTY));
    }

    @Test
    void wrapTopMovesConditionsIntoFabricArray() {
        JsonObject file = parse("{\"type\":\"mymod:thing\",\"conditions\":[{\"type\":\"forge:mod_loaded\",\"modid\":\"x\"}]}");
        JsonArray old = file.getAsJsonArray("conditions").deepCopy();

        ForgeDataConditions.wrapTop(file);

        assertFalse(file.has("conditions"));
        JsonObject condition = file.getAsJsonArray(ForgeDataConditions.FABRIC_KEY).get(0).getAsJsonObject();
        assertEquals("universalcraft:forge", condition.get("condition").getAsString());
        assertEquals(old, condition.get("conditions"));
    }

    @Test
    void wrapTopAppendsToExistingConditionObject() {
        JsonObject file = parse("{\"conditions\":[{\"type\":\"forge:true\"}],\"fabric:load_conditions\":{\"condition\":\"other\"}}");
        JsonObject old = file.getAsJsonObject(ForgeDataConditions.FABRIC_KEY).deepCopy();

        ForgeDataConditions.wrapTop(file);

        JsonArray all = file.getAsJsonArray(ForgeDataConditions.FABRIC_KEY);
        assertEquals(2, all.size());
        assertEquals(old, all.get(0));
        JsonObject added = all.get(1).getAsJsonObject();
        assertEquals("universalcraft:forge", added.get("condition").getAsString());
        assertEquals("[{\"type\":\"forge:true\"}]", added.get("conditions").toString());
    }

    @Test
    void wrapRecipeKeepsTheHolderBindableWhenItsConditionFails() {
        JsonObject file = parse("{\"type\":\"mymod:thing\",\"conditions\":[{\"type\":\"forge:false\"}],\"ingredient\":{}}");

        ForgeDataConditions.wrapRecipe(file);

        assertEquals("forge:conditional", file.get("type").getAsString());
        JsonObject entry = file.getAsJsonArray("recipes").get(0).getAsJsonObject();
        assertEquals("forge:false", entry.getAsJsonArray("conditions").get(0).getAsJsonObject().get("type").getAsString());
        assertEquals("mymod:thing", entry.getAsJsonObject("recipe").get("type").getAsString());
        assertFalse(entry.getAsJsonObject("recipe").has("conditions"));
        assertFalse(file.has(ForgeDataConditions.FABRIC_KEY));
    }

    @Test
    void guardConditionalPreservesLegacyAlternativesAtResourceLoad() {
        JsonObject file = parse("{\"type\":\"forge:conditional\",\"recipes\":["
                + "{\"conditions\":[{\"type\":\"forge:tag_empty\",\"tag\":\"forge:ores/tin\"}],\"recipe\":{\"type\":\"mymod:a\"}},"
                + "{\"recipe\":{\"type\":\"mymod:b\"}}]}");

        ForgeDataConditions.guardConditional(file);

        JsonObject condition = file.getAsJsonArray(ForgeDataConditions.FABRIC_KEY).get(0).getAsJsonObject();
        assertEquals("universalcraft:forge_any", condition.get("condition").getAsString());
        JsonArray alternatives = condition.getAsJsonArray("alternatives");
        assertEquals(2, alternatives.size());
        assertEquals("forge:tag_empty", alternatives.get(0).getAsJsonArray().get(0).getAsJsonObject().get("type").getAsString());
        assertEquals(0, alternatives.get(1).getAsJsonArray().size());
    }

    @Test
    void oldRecipesRewritesRecipeWithConditionsWhenEnabled() {
        String json = "{\"type\":\"mymod:thing\",\"conditions\":[{\"type\":\"forge:mod_loaded\",\"modid\":\"x\"}]}";
        Map<String, byte[]> files = files("data/mymod/recipe/a.json", json);
        Report report = new Report();
        OldRecipes recipes = new OldRecipes(new TreeSet<>()).fabricConditions(true);

        recipes.convert(files, report);

        assertTrue(recipes.usedConditions());
        assertTrue(report.blockers.isEmpty(), "blockers: " + report.blockers);
        JsonObject out = Converter.json(files.get("data/mymod/recipe/a.json"));
        assertFalse(out.has("conditions"));
        assertEquals("forge:conditional", out.get("type").getAsString());
        JsonObject entry = out.getAsJsonArray("recipes").get(0).getAsJsonObject();
        assertEquals("forge:mod_loaded", entry.getAsJsonArray("conditions").get(0).getAsJsonObject().get("type").getAsString());
        assertEquals("mymod:thing", entry.getAsJsonObject("recipe").get("type").getAsString());
    }

    @Test
    void oldRecipesRewritesAdvancementWithConditionsWhenEnabled() {
        String json = "{\"conditions\":[{\"type\":\"forge:mod_loaded\",\"modid\":\"x\"}],\"criteria\":{}}";
        Map<String, byte[]> files = files("data/mymod/advancement/a.json", json);
        Report report = new Report();
        OldRecipes recipes = new OldRecipes(new TreeSet<>()).fabricConditions(true);

        recipes.convert(files, report);

        JsonObject out = Converter.json(files.get("data/mymod/advancement/a.json"));
        assertFalse(out.has("conditions"));
        JsonObject condition = out.getAsJsonArray(ForgeDataConditions.FABRIC_KEY).get(0).getAsJsonObject();
        assertEquals("universalcraft:forge", condition.get("condition").getAsString());
    }

    @Test
    void oldRecipesWithoutFabricConditionsReportsBlocker() {
        String json = "{\"type\":\"mymod:thing\",\"conditions\":[{\"type\":\"forge:mod_loaded\",\"modid\":\"x\"}]}";
        Map<String, byte[]> files = files("data/mymod/recipe/a.json", json);
        Report report = new Report();
        OldRecipes recipes = new OldRecipes(new TreeSet<>());

        recipes.convert(files, report);

        assertFalse(recipes.usedConditions());
        assertTrue(report.blockers.stream().anyMatch(b -> b.contains("Forge conditions")),
                "blockers: " + report.blockers);
    }
}
