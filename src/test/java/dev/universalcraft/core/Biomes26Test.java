package dev.universalcraft.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** biomes26: 1.20.1 trees for 26.1 and later (WorldgenData: dirt_provider and force_dirt to below_trunk_provider). */
class Biomes26Test {
    private static final String TREE = """
            {"type": "minecraft:tree", "config": {
              "dirt_provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:dirt"}},
              "force_dirt": %s, "ignore_vines": true,
              "trunk_provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:oak_log", "Properties": {"axis": "y"}}}}}""";
    private static final String PATH = "data/t/worldgen/configured_feature/tree.json";

    private static JsonObject convert(String json, String target) {
        String path = WorldgenData.path(PATH, "1.20.1", target);
        return WorldgenData.convert(path, JsonParser.parseString(json), "1.20.1", target).getAsJsonObject();
    }

    @Test
    void withoutForceDirtTheOldDirtStays() {
        JsonObject tree = convert(TREE.formatted("false"), "26.4");
        assertFalse(tree.has("config"));
        assertFalse(tree.has("dirt_provider"));
        assertFalse(tree.has("force_dirt"));
        JsonObject below = tree.getAsJsonObject("below_trunk_provider");
        assertEquals("minecraft:rule_based", below.get("type").getAsString());
        JsonObject rule = below.getAsJsonArray("rules").get(0).getAsJsonObject();
        assertEquals(JsonParser.parseString("{\"type\": \"minecraft:simple\", \"state\": {\"id\": \"minecraft:dirt\"}}"), rule.get("then"));
        JsonObject not = rule.getAsJsonObject("if_true");
        assertEquals("minecraft:not", not.get("type").getAsString());
        JsonObject any = not.getAsJsonObject("predicate");
        assertEquals("minecraft:any_of", any.get("type").getAsString());
        assertEquals(JsonParser.parseString("{\"type\": \"minecraft:matching_block_tag\", \"tag\": \"minecraft:dirt\"}"), any.getAsJsonArray("predicates").get(0));
        String blocks = any.getAsJsonArray("predicates").get(1).getAsJsonObject().getAsJsonArray("blocks").toString();
        for (String b : new String[] {"podzol", "moss_block", "mud", "muddy_mangrove_roots"}) assertTrue(blocks.contains("minecraft:" + b), b);
        // grass and mycelium were not kept: the old placer put dirt there.
        assertFalse(blocks.contains("grass_block"));
        assertFalse(blocks.contains("mycelium"));
        assertEquals(JsonParser.parseString("{\"id\": \"minecraft:oak_log\", \"properties\": {\"axis\": \"y\"}}"),
                tree.getAsJsonObject("trunk_provider").get("state"));
    }

    @Test
    void withForceDirtTheProviderIsUsedAsIs() {
        JsonObject tree = convert(TREE.formatted("true"), "26.4");
        assertEquals(JsonParser.parseString("{\"type\": \"minecraft:simple\", \"state\": {\"id\": \"minecraft:dirt\"}}"), tree.get("below_trunk_provider"));
    }

    @Test
    void for26_1TheTreeKeepsItsConfigAndOldNames() {
        JsonObject config = convert(TREE.formatted("false"), "26.1").getAsJsonObject("config");
        assertFalse(config.has("dirt_provider"));
        JsonObject below = config.getAsJsonObject("below_trunk_provider");
        assertEquals("minecraft:rule_based_state_provider", below.get("type").getAsString());
        assertTrue(below.toString().contains("\"Name\":\"minecraft:dirt\""));
    }

    @Test
    void for1_21_10AndModTypesNothingChanges() {
        JsonElement tree = JsonParser.parseString(TREE.formatted("false"));
        assertEquals(tree, WorldgenData.convert(PATH, tree, "1.20.1", "1.21.10"));
        JsonObject modded = convert(TREE.formatted("false").replace("minecraft:tree", "tconstruct:slime_tree"), "26.4");
        assertTrue(modded.getAsJsonObject("config").has("dirt_provider"));
    }
}
