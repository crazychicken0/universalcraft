package dev.universalcraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

class OldRecipesTest {
    private static final String PATH = "data/mymod/recipe/cooking/soup.json";
    private static final String SOUP = "{\"type\":\"mymod:cooking\",\"ingredients\":[{\"item\":\"mymod:rice\"},{\"tag\":\"forge:crops\"}]}";

    private static String ingredients(boolean codec) {
        Map<String, byte[]> files = new HashMap<>();
        files.put(PATH, SOUP.getBytes(StandardCharsets.UTF_8));
        new OldRecipes(new TreeSet<>()).codecIngredients(codec).convert(files, new Report());
        return Converter.json(files.get(PATH)).get("ingredients").toString();
    }

    /** Alternatives in a list, and an ingredient in a field of the mod's own; a fluid's tag and the result stay. */
    @Test
    void ingredientsInsideListsAndOtherFields() {
        Map<String, byte[]> files = new HashMap<>();
        files.put(PATH, ("{\"type\":\"mymod:thing\",\"ingredients\":[[{\"item\":\"a:b\"},{\"item\":\"a:c\"}]],"
                + "\"function\":[{\"from\":{\"item\":\"a:d\"}}],\"fluid\":{\"tag\":\"c:water\"},\"result\":{\"item\":\"a:e\"}}")
                .getBytes(StandardCharsets.UTF_8));
        new OldRecipes(new TreeSet<>()).codecIngredients(true).convert(files, new Report());
        assertEquals("{\"type\":\"mymod:thing\",\"ingredients\":[[\"a:b\",\"a:c\"]],\"function\":[{\"from\":\"a:d\"}],"
                + "\"fluid\":{\"tag\":\"c:water\"},\"result\":{\"item\":\"a:e\"}}", Converter.json(files.get(PATH)).toString());
    }

    @Test
    void nestedMixedAlternativesUseFabricAnyAndKeepResults() {
        Map<String, byte[]> files = new HashMap<>();
        files.put(PATH, ("{\"type\":\"create:sequenced_assembly\",\"sequence\":[{"
                + "\"ingredients\":[[{\"item\":\"minecraft:iron_ingot\"},{\"tag\":\"c:nuggets/zinc\"}]],"
                + "\"results\":[{\"item\":\"create:precision_mechanism\"}]}]}").getBytes(StandardCharsets.UTF_8));

        new OldRecipes(new TreeSet<>()).codecIngredients(true).fabricIngredients(true).convert(files, new Report());

        var sequence = Converter.json(files.get(PATH)).getAsJsonObject().getAsJsonArray("sequence").get(0).getAsJsonObject();
        var any = sequence.getAsJsonArray("ingredients").get(0).getAsJsonObject();
        assertEquals("fabric:any", any.get("fabric:type").getAsString());
        assertEquals("minecraft:iron_ingot", any.getAsJsonArray("ingredients").get(0).getAsString());
        assertEquals("#c:nuggets/zinc", any.getAsJsonArray("ingredients").get(1).getAsString());
        assertEquals("create:precision_mechanism", sequence.getAsJsonArray("results").get(0).getAsJsonObject().get("item").getAsString());
    }

    @Test
    void neoforgeBlockTagUsesItsRegisteredFabricIngredientSerializer() {
        Map<String, byte[]> files = new HashMap<>();
        files.put(PATH, ("{\"type\":\"create:mixing\",\"ingredients\":[{\"type\":\"neoforge:block_tag\","
                + "\"tag\":\"minecraft:convertable_to_mud\"}]}").getBytes(StandardCharsets.UTF_8));

        new OldRecipes(new TreeSet<>()).codecIngredients(true).fabricIngredients(true).convert(files, new Report());

        var ingredient = Converter.json(files.get(PATH)).getAsJsonObject().getAsJsonArray("ingredients").get(0).getAsJsonObject();
        assertEquals("neoforge:block_tag", ingredient.get("fabric:type").getAsString());
        assertEquals("minecraft:convertable_to_mud", ingredient.get("tag").getAsString());
    }

    /** A Forge mod's serializer parses its ingredients itself and needs the objects. */
    @Test
    void ownRecipeTypeKeepsIngredientObjects() {
        assertEquals("[{\"item\":\"mymod:rice\"},{\"tag\":\"forge:crops\"}]", ingredients(false));
    }

    @Test
    void codecIngredientsBecomeStrings() {
        assertEquals("[\"mymod:rice\",\"#forge:crops\"]", ingredients(true));
    }
}
