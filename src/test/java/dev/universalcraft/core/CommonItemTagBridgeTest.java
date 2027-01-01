package dev.universalcraft.core;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommonItemTagBridgeTest {
    @Test
    void forgeRecipeConditionsAndIngredientsSeeNewerCommonTags() {
        Map<String, byte[]> files = new TreeMap<>();
        files.put("data/tconstruct/recipe/zinc.json", ("{\"type\":\"tconstruct:melting\",\"conditions\":["
                + "{\"type\":\"mantle:tag_filled\",\"tag\":\"forge:ingots/zinc\"}],"
                + "\"ingredient\":{\"tag\":\"forge:ingots/zinc\"},\"result\":{\"amount\":90,\"tag\":\"forge:molten_zinc\"}}").getBytes(StandardCharsets.UTF_8));
        files.put("data/tconstruct/recipe/brass.json", ("{\"type\":\"tconstruct:alloy\",\"conditions\":["
                + "{\"type\":\"mantle:tag_filled\",\"tag\":\"forge:ingots/brass\"}],"
                + "\"result\":{\"amount\":180,\"tag\":\"forge:molten_brass\"}}").getBytes(StandardCharsets.UTF_8));
        Report report = new Report();
        ForgePath.oldRecipes(Set.of(), true, "1.20.1", "26.4").convert(files, report);

        assertTrue(report.blockers.isEmpty(), () -> report.blockers.toString());
        for (String metal : Set.of("zinc", "brass")) {
            JsonObject alias = Converter.json(files.get("data/forge/tags/item/ingots/" + metal + ".json"));
            assertEquals("#c:ingots/" + metal, alias.getAsJsonArray("values").get(0).getAsJsonObject().get("id").getAsString());
            assertFalse(alias.getAsJsonArray("values").get(0).getAsJsonObject().get("required").getAsBoolean());
        }
        assertFalse(files.containsKey("data/forge/tags/item/molten_zinc.json"));
    }

    @Test
    void keepsExistingForgeTagDefinitions() {
        Map<String, byte[]> files = new TreeMap<>();
        byte[] own = "{\"values\":[\"example:zinc_ingot\"]}".getBytes(StandardCharsets.UTF_8);
        files.put("data/forge/tags/item/ingots/zinc.json", own);
        files.put("data/example/recipe/zinc.json", ("{\"type\":\"minecraft:crafting_shapeless\","
                + "\"ingredients\":[{\"tag\":\"forge:ingots/zinc\"}],\"result\":{\"item\":\"example:block\"}}").getBytes(StandardCharsets.UTF_8));
        ForgePath.oldRecipes(Set.of("forge:ingots/zinc"), true, "1.20.1", "26.4").convert(files, new Report());
        assertEquals(new String(own, StandardCharsets.UTF_8), new String(files.get("data/forge/tags/item/ingots/zinc.json"), StandardCharsets.UTF_8));
    }
}
