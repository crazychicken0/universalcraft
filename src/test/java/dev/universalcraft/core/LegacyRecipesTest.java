package dev.universalcraft.core;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LegacyRecipesTest {
    private final LegacyRecipes recipes = new LegacyRecipes(p -> true);

    @Test
    void metadataAndOreNamesBecomeIdsAndTags() {
        var now = recipes.recipe(JsonParser.parseString("""
                {"type":"minecraft:crafting_shaped","pattern":["ab"],
                 "key":{"a":{"item":"minecraft:planks","data":1},"b":{"type":"forge:ore_dict","ore":"logWood"}},
                 "result":{"item":"demo:chair","data":2,"count":4}}""").getAsJsonObject());
        assertEquals("minecraft:spruce_planks", now.getAsJsonObject("key").get("a").getAsString());
        assertEquals("#minecraft:logs", now.getAsJsonObject("key").get("b").getAsString());
        var result = now.getAsJsonObject("result");
        assertEquals("demo:chair", result.get("id").getAsString());
        assertEquals(4, result.get("count").getAsInt());
        assertEquals(2, result.getAsJsonObject("components").get("universalcraft:legacy_meta").getAsInt());
    }

    @Test
    void anyMetadataAndRenamedIds() {
        var now = recipes.recipe(JsonParser.parseString("""
                {"type":"minecraft:crafting_shapeless",
                 "ingredients":[{"item":"minecraft:wool","data":32767},{"item":"minecraft:noteblock"}],
                 "result":{"item":"minecraft:wool","data":14}}""").getAsJsonObject());
        assertEquals("#minecraft:wool", now.getAsJsonArray("ingredients").get(0).getAsString());
        assertEquals("minecraft:note_block", now.getAsJsonArray("ingredients").get(1).getAsString());
        assertEquals("minecraft:red_wool", now.getAsJsonObject("result").get("id").getAsString());
    }

    @Test
    void anUnknownRecipeTypeIsReported() {
        assertThrows(IllegalArgumentException.class,
                () -> recipes.recipe(JsonParser.parseString("{\"type\":\"demo:cutting\"}").getAsJsonObject()));
    }
}
