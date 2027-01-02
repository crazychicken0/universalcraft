package dev.universalcraft.core;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NeoPackFilterTest {
    @Test
    void blockedVanillaRecipesAreKeptAndOtherBlocksStay() {
        Map<String, byte[]> files = new HashMap<>();
        String name = "datapacks/x/pack.mcmeta";
        files.put(name, ("{\"pack\":{\"pack_format\":48},\"filter\":{\"block\":[{\"namespace\":\"minecraft\",\"path\":\"recipe/chest\"},"
                + "{\"namespace\":\"minecraft\",\"path\":\"loot_table/x\"}]}}").getBytes(StandardCharsets.UTF_8));
        NeoDataConditions.keepVanillaRecipes(files, new Report());
        var block = JsonParser.parseString(new String(files.get(name), StandardCharsets.UTF_8)).getAsJsonObject()
                .getAsJsonObject("filter").getAsJsonArray("block");
        assertEquals(1, block.size());
        assertEquals("loot_table/x", block.get(0).getAsJsonObject().get("path").getAsString());
    }
}