package dev.universalcraft.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.crafting.conditions.ICondition;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Forge's condition JSON as Forge reads it: all of a list must pass; and, or, not; unknown types are errors. */
class ForgeConditionLogicTest {
    private static boolean test(String json) {
        return CraftingHelper.processConditions((JsonArray) JsonParser.parseString(json), ICondition.IContext.EMPTY);
    }

    @Test
    void combinators() {
        assertTrue(test("[]"));
        assertTrue(test("[{\"type\":\"forge:true\"}]"));
        assertFalse(test("[{\"type\":\"forge:true\"},{\"type\":\"forge:false\"}]"));
        assertTrue(test("[{\"type\":\"forge:not\",\"value\":{\"type\":\"forge:false\"}}]"));
        assertTrue(test("[{\"type\":\"forge:or\",\"values\":[{\"type\":\"forge:false\"},{\"type\":\"forge:true\"}]}]"));
        assertFalse(test("[{\"type\":\"forge:and\",\"values\":[{\"type\":\"forge:true\"},{\"type\":\"forge:false\"}]}]"));
    }

    @Test
    void unknownTypeIsAnError() {
        assertThrows(JsonSyntaxException.class, () -> test("[{\"type\":\"nobody:nothing\"}]"));
    }

    @Test
    void serializesBack() {
        var json = JsonParser.parseString("{\"type\":\"forge:not\",\"value\":{\"type\":\"forge:true\"}}").getAsJsonObject();
        assertEquals(json, CraftingHelper.serialize(CraftingHelper.getCondition(json)));
    }
}