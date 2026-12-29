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
