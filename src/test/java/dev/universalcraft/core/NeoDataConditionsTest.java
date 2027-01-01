package dev.universalcraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class NeoDataConditionsTest {
    private static final String PATH = "data/example/recipe/trim.json";

    private static JsonObject convert(String input, Report report) {
        Map<String, byte[]> files = new HashMap<>();
        files.put(PATH, input.getBytes(StandardCharsets.UTF_8));
        NeoDataConditions.convert(files, report);
        return Converter.json(files.get(PATH));
    }

    @Test
    void keepsExistingFabricConditionsAndDeduplicatesEquivalentNeoForgeConditions() {
        Report report = new Report();
        JsonObject file = convert("{\"fabric:load_conditions\":[{\"condition\":\"fabric:all_mods_loaded\",\"values\":[\"create\"]}],"
                + "\"neoforge:conditions\":[{\"type\":\"neoforge:mod_loaded\",\"modid\":\"create\"}]}", report);

        assertFalse(file.has("neoforge:conditions"));
        assertEquals(1, file.getAsJsonArray("fabric:load_conditions").size());
        assertTrue(report.warnings.isEmpty());
    }

    @Test
    void combinesDifferentFabricAndNeoForgeConditions() {
        JsonObject file = convert("{\"fabric:load_conditions\":{\"condition\":\"fabric:true\"},"
                + "\"neoforge:conditions\":[{\"type\":\"neoforge:item_exists\",\"item\":\"example:trim\"}]}", new Report());

        assertFalse(file.has("neoforge:conditions"));
        JsonArray all = file.getAsJsonArray("fabric:load_conditions");
        assertEquals("fabric:true", all.get(0).getAsJsonObject().get("condition").getAsString());
        JsonObject translated = all.get(1).getAsJsonObject();
        assertEquals("fabric:registry_contains", translated.get("condition").getAsString());
        assertEquals("minecraft:item", translated.get("registry").getAsString());
    }

    @Test
    void dropsUnreadNeoForgeKeyButPreservesExistingFabricConditions() {
        Report report = new Report();
        JsonObject file = convert("{\"fabric:load_conditions\":[{\"condition\":\"fabric:true\"}],"
                + "\"neoforge:conditions\":[{\"type\":\"example:unknown\"}]}", report);

        assertFalse(file.has("neoforge:conditions"));
        assertEquals("fabric:true", file.getAsJsonArray("fabric:load_conditions").get(0).getAsJsonObject()
                .get("condition").getAsString());
        assertEquals(1, report.warnings.size());
    }

    @Test
    void normalizesLegacyFabricSingleModConditionAndDeduplicatesNeoForgeEquivalent() {
        JsonObject file = convert("{\"fabric:load_conditions\":[{\"condition\":\"fabric:mod_loaded\",\"modid\":\"create\"}],"
                + "\"neoforge:conditions\":[{\"type\":\"neoforge:mod_loaded\",\"modid\":\"create\"}]}", new Report());

        JsonArray conditions = file.getAsJsonArray("fabric:load_conditions");
        assertEquals(1, conditions.size());
        assertEquals("fabric:all_mods_loaded", conditions.get(0).getAsJsonObject().get("condition").getAsString());
        assertEquals("create", conditions.get(0).getAsJsonObject().getAsJsonArray("values").get(0).getAsString());
    }

    @Test
    void keepsNormalizedFabricConditionsWhenNeoForgeConditionCannotBeRead() {
        JsonObject file = convert("{\"fabric:load_conditions\":[{\"condition\":\"fabric:mod_loaded\",\"modid\":\"quark\"}],"
                + "\"neoforge:conditions\":[{\"type\":\"supplementaries:flag\",\"flag\":\"placeable_books\"}]}", new Report());

        assertFalse(file.has("neoforge:conditions"));
        JsonObject kept = file.getAsJsonArray("fabric:load_conditions").get(0).getAsJsonObject();
        assertEquals("fabric:all_mods_loaded", kept.get("condition").getAsString());
        assertEquals("quark", kept.getAsJsonArray("values").get(0).getAsString());
    }

    @Test
    void dropsOnlyMatchingUnsupportedFabricCopyAndKeepsOtherPairedConditions() {
        Report report = new Report();
        JsonObject file = convert("{\"fabric:load_conditions\":["
                + "{\"condition\":\"fabric:mod_loaded\",\"modid\":\"horse_colors\"},"
                + "{\"condition\":\"supplementaries:flag\",\"flag\":\"placeable_books\"},"
                + "{\"condition\":\"fabric:not\",\"value\":{\"condition\":\"supplementaries:flag\",\"flag\":\"flax\"}},"
                + "{\"condition\":\"fabric:true\"}],"
                + "\"neoforge:conditions\":["
                + "{\"type\":\"neoforge:mod_loaded\",\"modid\":\"horse_colors\"},"
                + "{\"type\":\"supplementaries:flag\",\"flag\":\"placeable_books\"},"
                + "{\"type\":\"neoforge:not\",\"value\":{\"type\":\"supplementaries:flag\",\"flag\":\"flax\"}}]}", report);

        assertFalse(file.has("neoforge:conditions"));
        JsonArray conditions = file.getAsJsonArray("fabric:load_conditions");
        assertEquals(2, conditions.size());
        assertEquals("fabric:all_mods_loaded", conditions.get(0).getAsJsonObject().get("condition").getAsString());
        assertEquals("fabric:true", conditions.get(1).getAsJsonObject().get("condition").getAsString());
        assertTrue(report.warnings.iterator().next().contains("supplementaries:flag"));
    }

    @Test
    void normalizesFabricConditionsEvenWhenNoNeoForgeKeyIsPresent() {
        JsonObject file = convert("{\"fabric:load_conditions\":["
                + "{\"condition\":\"fabric:mod_loaded\",\"modid\":\"create\"},"
                + "{\"condition\":\"fabric:tag_empty\",\"tag\":\"c:ingots/lead\"}]}", new Report());

        JsonArray conditions = file.getAsJsonArray("fabric:load_conditions");
        assertEquals("fabric:all_mods_loaded", conditions.get(0).getAsJsonObject().get("condition").getAsString());
        assertEquals("fabric:not", conditions.get(1).getAsJsonObject().get("condition").getAsString());
        assertEquals("fabric:tags_populated", conditions.get(1).getAsJsonObject().getAsJsonObject("value")
                .get("condition").getAsString());
    }

    @Test
    void restoresConditionKeyAfterTheWorldgenCodecRewriteUsesType() {
        JsonObject file = convert("{\"fabric:load_conditions\":["
                + "{\"type\":\"fabric:mod_loaded\",\"modid\":\"quark\"},"
                + "{\"type\":\"fabric:tag_empty\",\"tag\":\"c:ingots/lead\"}]}", new Report());

        JsonArray conditions = file.getAsJsonArray("fabric:load_conditions");
        assertEquals("fabric:all_mods_loaded", conditions.get(0).getAsJsonObject().get("condition").getAsString());
        assertEquals("fabric:not", conditions.get(1).getAsJsonObject().get("condition").getAsString());
    }
}
