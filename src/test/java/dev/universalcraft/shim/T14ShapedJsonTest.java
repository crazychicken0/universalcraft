package dev.universalcraft.shim;

import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The 1.20.1 pattern helpers of shaped recipes. */
class T14ShapedJsonTest {
    private static String[] pattern(String json) {
        return T14ShapedJson.patternFromJson(JsonParser.parseString(json).getAsJsonArray());
    }

    @Test
    void readsRowsAndRefusesBadOnes() {
        assertArrayEquals(new String[] {"ab ", " b ", "   "}, pattern("[\"ab \", \" b \", \"   \"]"));
        for (String bad : new String[] {"[]", "[\"a\",\"a\",\"a\",\"a\"]", "[\"aaaa\"]", "[\"aa\",\"a\"]", "[[1]]"}) {
            assertThrows(JsonSyntaxException.class, () -> pattern(bad), bad);
        }
    }

    @Test
    void shrinksToWhatIsUsed() {
        assertArrayEquals(new String[] {"a"}, T14ShapedJson.shrink(new String[] {"   ", " a ", "   "}));
        assertArrayEquals(new String[] {" a", "  ", "b "}, T14ShapedJson.shrink(new String[] {"  a", "   ", " b ", "   "}));
        assertArrayEquals(new String[] {"ab", "cd"}, T14ShapedJson.shrink(new String[] {"ab", "cd"}));
        assertArrayEquals(new String[0], T14ShapedJson.shrink(new String[] {"  ", "  "}));
        assertArrayEquals(new String[0], T14ShapedJson.shrink(new String[0]));
    }
}
