package dev.universalcraft.nativemod;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModInfoTest {
    private static final String BASE = "\"schema\": 1, \"id\": \"my_mod\", \"version\": \"1.0.0\", \"main\": \"com.example.Main\"";

    private static String refusal(String json) {
        return assertThrows(ModInfo.Bad.class, () -> ModInfo.parse(json)).getMessage();
    }

    @Test
    void readsEveryField() throws ModInfo.Bad {
        ModInfo m = ModInfo.parse("\uFEFF{" + BASE + ", \"name\": \"My Mod\", \"description\": \"d\", \"authors\": [\"a\", \"b\"],"
                + " \"license\": \"MIT\", \"depends\": {\"other\": \">=1.0 <2.0\", \"minecraft\": \"*\"}}");
        assertEquals("my_mod", m.id());
        assertEquals("1.0.0", m.version());
        assertEquals("com.example.Main", m.main());
        assertEquals("My Mod", m.name());
        assertEquals(List.of("a", "b"), m.authors());
        assertEquals(Map.of("other", ">=1.0 <2.0", "minecraft", "*"), m.depends());
        assertEquals(List.of(), m.warnings());
    }

    @Test
    void optionalFieldsMayBeAbsent() throws ModInfo.Bad {
        ModInfo m = ModInfo.parse("{" + BASE + "}");
        assertEquals("my_mod", m.name());
        assertEquals("", m.description());
        assertEquals(List.of(), m.authors());
        assertEquals(Map.of(), m.depends());
    }

    @Test
    void unknownFieldsWarn() throws ModInfo.Bad {
        assertEquals(List.of("unknown field \"icon\" is ignored"), ModInfo.parse("{" + BASE + ", \"icon\": \"x.png\"}").warnings());
    }

    @Test
    void refusalsNameTheFieldAndWhatIsExpected() {
        assertTrue(refusal("{ \"schema\": 1, ").startsWith("universalcraft.mod.json is not valid JSON"));
        assertTrue(refusal("[1]").contains("not valid JSON"));
        assertTrue(refusal("").contains("not valid JSON"));
        assertTrue(refusal("{}").contains("\"schema\" is missing"));
        assertTrue(refusal("{\"schema\": \"1\"}").contains("\"schema\""));
        assertTrue(refusal("{\"schema\": 1.5}").contains("expected the number 1"));
        for (String field : List.of("id", "version", "main")) {
            String without = "{" + BASE.replaceAll(",? *\"" + field + "\": \"[^\"]*\"", "") + "}";
            assertTrue(refusal(without).startsWith("\"" + field + "\" is missing; expected "), without);
        }
        assertTrue(refusal("{" + BASE.replace("my_mod", "My Mod") + "}").startsWith("\"id\" is \"My Mod\"; expected"));
        assertTrue(refusal("{" + BASE.replace("my_mod", "minecraft") + "}").contains("taken"));
        assertTrue(refusal("{" + BASE.replace("com.example.Main", "com/example/Main") + "}").startsWith("\"main\""));
        assertTrue(refusal("{" + BASE.replace("\"1.0.0\"", "2") + "}").startsWith("\"version\" is 2; expected"));
        assertTrue(refusal("{" + BASE + ", \"authors\": \"a\"}").startsWith("\"authors\""));
        assertTrue(refusal("{" + BASE + ", \"depends\": [\"x\"]}").startsWith("\"depends\""));
        assertTrue(refusal("{" + BASE + ", \"depends\": {\"x\": \">=1.0 <<\"}}").contains("version range"));
    }

    @Test
    void aNewerSchemaIsRefusedBeforeItsFieldsAreJudged() {
        assertTrue(refusal("{\"schema\": 2, \"id\": 7}").contains("needs a newer UniversalCraft"));
    }
}
