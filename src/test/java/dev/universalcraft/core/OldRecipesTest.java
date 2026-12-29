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
