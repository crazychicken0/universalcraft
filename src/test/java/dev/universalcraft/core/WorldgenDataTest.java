package dev.universalcraft.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** world26: world generation data of 1.20.1 for 1.21.10 and 26.4 (WorldgenData). */
class WorldgenDataTest {
    private static final String GEODE = """
            {"type": "minecraft:geode", "config": {
              "blocks": {"filling_provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:air"}},
                         "inner_placements": [{"Name": "minecraft:amethyst_cluster", "Properties": {"facing": "up"}}]},
              "outer_wall_distance": {"type": "minecraft:uniform", "value": {"min_inclusive": 6, "max_inclusive": 9}},
              "point_offset": {"type": "minecraft:constant", "value": 2}}}""";
    private static final String TREE = """
            {"type": "tconstruct:slime_tree", "config": {"trunk_provider": {"type": "minecraft:simple_state_provider",
              "state": {"Name": "minecraft:oak_log", "Properties": {"axis": "y"}}}, "base_height": 4}}""";

    private static JsonElement json(String s) {
        return JsonParser.parseString(s);
    }

    @Test
    void for1_21_10OnlyTheProvidersAreWrittenInline() {
        JsonElement out = WorldgenData.convert("data/t/worldgen/configured_feature/g.json", json(GEODE), "1.20.1", "1.21.10");
        assertEquals(json("{\"type\": \"minecraft:uniform\", \"min_inclusive\": 6, \"max_inclusive\": 9}"),
                out.getAsJsonObject().getAsJsonObject("config").get("outer_wall_distance"));
        assertEquals(json("{\"type\": \"minecraft:constant\", \"value\": 2}"), out.getAsJsonObject().getAsJsonObject("config").get("point_offset"));
        assertTrue(out.toString().contains("\"Name\""));
        assertEquals("data/t/worldgen/configured_feature/g.json", WorldgenData.path("data/t/worldgen/configured_feature/g.json", "1.20.1", "1.21.10"));
        // A mod made for 1.21 already has today's format.
        assertEquals(json(GEODE), WorldgenData.convert("data/t/worldgen/configured_feature/g.json", json(GEODE), "1.21", "1.21.10"));
    }

    @Test
    void for26_4GameFeaturesAreInlineAndStatesUseId() {
        String path = WorldgenData.path("data/t/worldgen/configured_feature/g.json", "1.20.1", "26.4");
        assertEquals("data/t/worldgen/feature/g.json", path);
        JsonElement out = WorldgenData.convert(path, json(GEODE), "1.20.1", "26.4");
        assertEquals(json("""
                {"type": "minecraft:geode",
                 "blocks": {"filling_provider": {"type": "minecraft:simple", "state": {"id": "minecraft:air"}},
                            "inner_placements": [{"id": "minecraft:amethyst_cluster", "properties": {"facing": "up"}}]},
                 "outer_wall_distance": {"type": "minecraft:uniform", "min_inclusive": 6, "max_inclusive": 9},
                 "point_offset": {"type": "minecraft:constant", "value": 2}}"""), out);
    }

    @Test
    void for26_4AModsFeatureKeepsItsConfig() {
        JsonElement out = WorldgenData.convert("data/t/worldgen/feature/tree.json", json(TREE), "1.20.1", "26.4");
        assertEquals(json("""
                {"type": "tconstruct:slime_tree", "config": {"trunk_provider": {"type": "minecraft:simple",
                  "state": {"id": "minecraft:oak_log", "properties": {"axis": "y"}}}, "base_height": 4}}"""), out);
    }

    @Test
    void for26_4OldBiomeCarversAndPlacementOffsetsAreTranslated() {
        JsonElement biome = WorldgenData.convert("data/t/worldgen/biome/b.json", json("""
                {"carvers": {"air": ["minecraft:cave", "t:carver"], "liquid": ["t:liquid"]},
                 "features": []}
                """), "1.20.1", "26.4");
        assertEquals(json("[\"minecraft:cave\",\"t:carver\",\"t:liquid\"]"), biome.getAsJsonObject().get("carvers"));

        JsonElement placed = WorldgenData.convert("data/t/worldgen/placed_feature/p.json", json("""
                {"feature": "t:feature", "placement": [{"type": "minecraft:random_offset", "xz_spread": 0, "y_spread": 1}]}
                """), "1.20.1", "26.4");
        assertEquals(json("""
                {"type":"minecraft:offset", "x":0, "y":1, "z":0}
                """), placed.getAsJsonObject().getAsJsonArray("placement").get(0));
    }

    @Test
    void for26_4StructureSpawnsUseFlattenedWeightedEntries() {
        JsonElement structure = WorldgenData.convert("data/supplementaries/worldgen/structure/galleon.json", json("""
                {"spawn_overrides":{"monster":{"bounding_box":"piece","spawns":[
                  {"type":"minecraft:pillager","weight":5,"minCount":1,"maxCount":2},
                  {"type":"supplementaries:plunderer","weight":7,"minCount":1,"maxCount":1},
                  {"weight":3,"data":{"type":"minecraft:magma_cube","count":{"type":"minecraft:uniform","min_inclusive":4,"max_inclusive":6}}}]}}}
                """), "1.21.1", "26.4");
        assertEquals(json("""
                {"spawn_overrides":{"monster":{"bounding_box":"piece","spawns":[
                  {"type":"minecraft:pillager","weight":5,"count":{"type":"minecraft:uniform","min_inclusive":1,"max_inclusive":2}},
                  {"type":"supplementaries:plunderer","weight":7,"count":1},
                  {"type":"minecraft:magma_cube","weight":3,"count":{"type":"minecraft:uniform","min_inclusive":4,"max_inclusive":6}}]}}}
                """), structure);
    }

    @Test
    void for26_4CreatesEmptyLocalBiomeTagsReferencedByStructures() {
        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put("data/supplementaries/worldgen/structure/galleon.json", json("""
                {"biomes":"#supplementaries:has_galleons"}
                """).toString().getBytes(StandardCharsets.UTF_8));
        files.put("data/supplementaries/worldgen/structure/road_sign.json", json("""
                {"biomes":["#supplementaries:has_road_signs","#minecraft:has_structure/mineshaft"]}
                """).toString().getBytes(StandardCharsets.UTF_8));

        WorldgenData.convert(files, "1.21.1", "26.4");

        assertEquals(json("{\"replace\":false,\"values\":[]}"),
                JsonParser.parseString(new String(files.get("data/supplementaries/tags/worldgen/biome/has_galleons.json"), StandardCharsets.UTF_8)));
        assertTrue(files.containsKey("data/supplementaries/tags/worldgen/biome/has_road_signs.json"));
        assertFalse(files.containsKey("data/minecraft/tags/worldgen/biome/has_structure/mineshaft.json"));
    }

    /** As the game's own cave_vines and end_gateway_return changed; the last one is 1.20.1's notation of a provider. */
    @Test
    void randomOffsetKeepsItsProviders() {
        JsonElement placed = WorldgenData.convert("data/t/worldgen/placed_feature/p.json", json("""
                {"feature": "t:feature", "placement": [
                  {"type": "minecraft:random_offset", "xz_spread": 0, "y_spread": -1},
                  {"type": "random_offset", "xz_spread": {"type": "minecraft:trapezoid", "min": -7, "max": 7, "plateau": 0}, "y_spread": 2},
                  {"type": "minecraft:random_offset", "xz_spread": 0,
                   "y_spread": {"type": "minecraft:uniform", "value": {"min_inclusive": 3, "max_inclusive": 9}}}]}
                """), "1.20.1", "26.4");
        assertEquals(json("""
                [{"type": "minecraft:offset", "x": 0, "y": -1, "z": 0},
                 {"type": "minecraft:offset", "x": {"type": "minecraft:trapezoid", "min": -7, "max": 7, "plateau": 0}, "y": 2,
                  "z": {"type": "minecraft:trapezoid", "min": -7, "max": 7, "plateau": 0}},
                 {"type": "minecraft:offset", "x": 0, "y": {"type": "minecraft:uniform", "min_inclusive": 3, "max_inclusive": 9}, "z": 0}]
                """), placed.getAsJsonObject().get("placement"));
    }

    @Test
    void for26_4RenamedVanillaPlacedFeatureReferencesAreUpdated() {
        String oldId = "minecraft:trees_birch_and_oak";
        String newId = "minecraft:trees_birch_and_oak_leaf_litter";
        String path = "data/t/worldgen/biome/b.json";
        JsonElement oldBiome = json("{\"features\":[[\"" + oldId + "\"]]}");
        assertEquals(json("{\"features\":[[\"" + newId + "\"]]}"),
                WorldgenData.convert(path, oldBiome, "1.20.1", "26.4"));
        assertEquals(oldBiome, WorldgenData.convert(path, oldBiome, "1.20.1", "1.21.10"));
    }

    @Test
    void for26_4LegacyBoatEntitiesUseOakVariants() {
        JsonElement pool = WorldgenData.convert("data/supplementaries/worldgen/template_pool/galleon/boats.json", json("""
                {"elements":[{"element":{"type":"minecraft:single","location":"supplementaries:galleon/boat",
                  "processors":"minecraft:empty","projection":"rigid","entity":"minecraft:boat"},"weight":1},
                  {"entity":"minecraft:chest_boat"}]}
                """), "1.21.1", "26.4");
        assertEquals(json("""
                {"elements":[{"element":{"type":"minecraft:single","location":"supplementaries:galleon/boat",
                  "processors":"minecraft:empty","projection":"rigid","entity":"minecraft:oak_boat"},"weight":1},
                  {"entity":"minecraft:oak_chest_boat"}]}
                """), pool);
        JsonElement oldTarget = WorldgenData.convert("data/supplementaries/worldgen/template_pool/galleon/boats.json",
                json("{\"entity\":\"minecraft:boat\"}"), "1.21.1", "1.21.10");
        assertEquals(json("{\"entity\":\"minecraft:boat\"}"), oldTarget);
    }

    @Test
    void filesAreMovedAndOthersLeftAlone() {
        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put("data/t/worldgen/configured_feature/g.json", GEODE.getBytes(StandardCharsets.UTF_8));
        files.put("data/t/recipe/r.json", "{\"Name\": \"x\"}".getBytes(StandardCharsets.UTF_8));
        WorldgenData.convert(files, "1.20.1", "26.4");
        assertFalse(files.containsKey("data/t/worldgen/configured_feature/g.json"));
        assertTrue(files.containsKey("data/t/worldgen/feature/g.json"));
        assertEquals("{\"Name\": \"x\"}", new String(files.get("data/t/recipe/r.json"), StandardCharsets.UTF_8));
    }

    @Test
    void worldgenCommentsAreRemovedWithoutChangingStringValues() {
        String source = "{\n  // lenient worldgen comment\n  \"name\": \"supplementaries:road_sign/https://example.invalid/a//b\",\n"
                + "  \"elements\": []\n}";
        Map<String, byte[]> files = new LinkedHashMap<>();
        String path = "data/supplementaries/worldgen/template_pool/road_sign/feature_pool.json";
        files.put(path, source.getBytes(StandardCharsets.UTF_8));

        WorldgenData.convert(files, "1.21.1", "26.4");

        String converted = new String(files.get(path), StandardCharsets.UTF_8);
        assertEquals("supplementaries:road_sign/https://example.invalid/a//b", JsonParser.parseString(converted).getAsJsonObject().get("name").getAsString());
        assertFalse(converted.contains("lenient worldgen comment"));
    }
}
