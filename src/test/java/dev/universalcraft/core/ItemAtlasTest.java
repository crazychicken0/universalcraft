package dev.universalcraft.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Item model atlas splitting for item definitions converted to 1.21.11 and later. */
class ItemAtlasTest {
    private static JsonElement json(String value) {
        return JsonParser.parseString(value);
    }

    private static Map<String, byte[]> map() {
        return new LinkedHashMap<>();
    }

    private static void put(Map<String, byte[]> files, String path, String value) {
        files.put(path, value.getBytes(StandardCharsets.UTF_8));
    }

    private static JsonObject items(Map<String, byte[]> files) {
        return JsonParser.parseString(new String(files.get("assets/minecraft/atlases/items.json"), StandardCharsets.UTF_8))
                .getAsJsonObject();
    }

    @Test
    void createExtendoGripGetsBlockAliasAndWrapper() {
        Map<String, byte[]> files = map();
        put(files, "assets/create/items/extendo_grip.json",
                "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"create:item/extendo_grip\"}}");
        put(files, "assets/create/models/item/extendo_grip.json",
                "{\"parent\":\"create:item/extendo_grip/item\"}");
        put(files, "assets/create/models/item/extendo_grip/item.json",
                "{\"textures\":{\"3\":\"create:block/mechanical_press_pole\",\"4\":\"create:item/extendo_grip\",\"particle\":\"#4\"}}");

        ItemAtlas.convert(files, "1.21.1", "1.21.11");

        assertTrue(files.containsKey("assets/create/models/item/universalcraft/extendo_grip.json"));
        JsonObject wrapper = JsonParser.parseString(new String(
                files.get("assets/create/models/item/universalcraft/extendo_grip.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        assertEquals(json("{\"parent\":\"create:item/extendo_grip\",\"textures\":"
                + "{\"3\":\"create:item/universalcraft/block/mechanical_press_pole\"}}"), wrapper);

        JsonObject definition = JsonParser.parseString(new String(
                files.get("assets/create/items/extendo_grip.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        assertEquals("create:item/universalcraft/extendo_grip",
                definition.getAsJsonObject("model").get("model").getAsString());
        assertEquals(json("{\"sources\":[{\"type\":\"minecraft:single\","
                + "\"resource\":\"create:block/mechanical_press_pole\","
                + "\"sprite\":\"create:item/universalcraft/block/mechanical_press_pole\"}]}"), items(files));
    }

    @Test
    void createPalettedTrimIsCopiedToItemsAndUsesNoAlias() {
        Map<String, byte[]> files = map();
        put(files, "assets/create/items/cardboard_helmet_amethyst_trim.json",
                "{\"model\":{\"type\":\"model\",\"model\":\"create:item/cardboard_helmet_amethyst_trim\"}}");
        put(files, "assets/create/models/item/cardboard_helmet_amethyst_trim.json",
                "{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"create:item/cardboard_helmet\","
                        + "\"layer1\":\"create:trims/items/card_helmet_trim_amethyst\"}}");
        put(files, "assets/minecraft/atlases/blocks.json",
                "{\"sources\":[{\"type\":\"paletted_permutations\","
                        + "\"textures\":[\"create:trims/items/card_helmet_trim\"],"
                        + "\"palette_key\":\"minecraft:trims/color_palettes/trim_palette\","
                        + "\"permutations\":{\"amethyst\":\"minecraft:trims/color_palettes/amethyst\"}}]}");

        ItemAtlas.convert(files, "1.21.1", "26.4");

        JsonObject source = items(files).getAsJsonArray("sources").get(0).getAsJsonObject();
        assertEquals(json("{\"type\":\"paletted_permutations\","
                + "\"textures\":[\"create:trims/items/card_helmet_trim\"],"
                + "\"palette_key\":\"minecraft:trims/color_palettes/trim_palette\","
                + "\"permutations\":{\"amethyst\":\"minecraft:trims/color_palettes/amethyst\"}}"), source);
        assertFalse(files.containsKey("assets/create/models/item/universalcraft/cardboard_helmet_amethyst_trim.json"));
        assertEquals(json("{\"model\":{\"type\":\"model\",\"model\":\"create:item/cardboard_helmet_amethyst_trim\"}}"),
                JsonParser.parseString(new String(files.get("assets/create/items/cardboard_helmet_amethyst_trim.json"),
                        StandardCharsets.UTF_8)));
    }

    @Test
    void referencesOverridesLoopsLoaderAndUniformModels() {
        Map<String, byte[]> files = map();
        put(files, "assets/test/items/mixed.json",
                "{\"nested\":{\"minecraft:condition\":{\"type\":\"minecraft:model\",\"model\":\"test:item/mixed\"}}}");
        put(files, "assets/test/models/item/mixed.json",
                "{\"parent\":\"test:item/base\",\"textures\":{\"block\":\"#direct\"}}");
        put(files, "assets/test/models/item/base.json",
                "{\"textures\":{\"direct\":\"test:block/stone\",\"item\":\"test:item/tool\"}}");
        ItemAtlas.convert(files, "1.21.1", "1.21.11");
        assertTrue(files.containsKey("assets/test/models/item/universalcraft/mixed.json"));
        assertEquals("test:item/universalcraft/mixed",
                JsonParser.parseString(new String(files.get("assets/test/items/mixed.json"), StandardCharsets.UTF_8))
                        .getAsJsonObject().getAsJsonObject("nested").getAsJsonObject("minecraft:condition")
                        .get("model").getAsString());

        Map<String, byte[]> blockOnly = map();
        put(blockOnly, "assets/test/items/block.json",
                "{\"model\":{\"type\":\"model\",\"model\":\"test:item/block\"}}");
        put(blockOnly, "assets/test/models/item/block.json",
                "{\"textures\":{\"0\":\"test:block/stone\",\"1\":\"minecraft:block/dirt\"}}");
        ItemAtlas.convert(blockOnly, "1.21.1", "1.21.11");
        assertFalse(blockOnly.containsKey("assets/minecraft/atlases/items.json"));

        Map<String, byte[]> itemOnly = map();
        put(itemOnly, "assets/test/items/item.json",
                "{\"model\":{\"type\":\"model\",\"model\":\"test:item/item\"}}");
        put(itemOnly, "assets/test/models/item/item.json",
                "{\"textures\":{\"0\":\"test:item/tool\",\"1\":\"minecraft:item/diamond\"}}");
        Map<String, byte[]> itemBefore = new LinkedHashMap<>(itemOnly);
        ItemAtlas.convert(itemOnly, "1.21.1", "1.21.11");
        assertEquals(itemBefore, itemOnly);

        Map<String, byte[]> loop = map();
        put(loop, "assets/test/items/loop.json",
                "{\"model\":{\"type\":\"model\",\"model\":\"test:item/loop\"}}");
        put(loop, "assets/test/models/item/loop.json",
                "{\"parent\":\"test:item/other\",\"textures\":{\"0\":\"test:block/a\",\"1\":\"test:item/a\"}}");
        put(loop, "assets/test/models/item/other.json",
                "{\"parent\":\"test:item/loop\",\"textures\":{\"2\":\"test:block/b\"}}");
        ItemAtlas.convert(loop, "1.21.1", "1.21.11");
        assertTrue(loop.containsKey("assets/test/models/item/universalcraft/loop.json"));

        Map<String, byte[]> loader = map();
        put(loader, "assets/test/items/load.json",
                "{\"model\":{\"type\":\"model\",\"model\":\"test:item/load\"}}");
        put(loader, "assets/test/models/item/load.json",
                "{\"loader\":\"test:loader\",\"textures\":{\"0\":\"test:block/a\",\"1\":\"test:item/a\"}}");
        Map<String, byte[]> before = new LinkedHashMap<>(loader);
        ItemAtlas.convert(loader, "1.21.1", "1.21.11");
        assertEquals(before, loader);
    }

    @Test
    void existingSourcesAndRangesArePreserved() {
        Map<String, byte[]> files = map();
        put(files, "assets/test/items/mixed.json",
                "{\"model\":{\"type\":\"model\",\"model\":\"test:item/mixed\"}}");
        put(files, "assets/test/models/item/mixed.json",
                "{\"textures\":{\"0\":\"test:block/a\",\"1\":\"test:item/a\"}}");
        put(files, "assets/minecraft/atlases/items.json",
                "{\"sources\":[{\"type\":\"minecraft:directory\",\"source\":\"item\"}]}");

        ItemAtlas.convert(files, "1.21.1", "1.21.11");
        JsonObject atlas = items(files);
        assertEquals(json("{\"sources\":["
                + "{\"type\":\"minecraft:directory\",\"source\":\"item\"},"
                + "{\"type\":\"minecraft:single\",\"resource\":\"test:block/a\","
                + "\"sprite\":\"test:item/universalcraft/block/a\"}]}"), atlas);

        Map<String, byte[]> outside = new LinkedHashMap<>(files);
        ItemAtlas.convert(outside, "1.21.11", "1.21.11");
        assertEquals(files, outside);
        ItemAtlas.convert(outside, "1.21.1", "1.21.10");
        assertEquals(files, outside);
    }

    @Test
    void childOverrideAndAllBlockPalettedSpriteAreHandled() {
        Map<String, byte[]> files = map();
        put(files, "assets/test/items/mixed.json",
                "{\"model\":{\"type\":\"model\",\"model\":\"test:item/mixed\"}}");
        put(files, "assets/test/models/item/mixed.json",
                "{\"parent\":\"test:item/base\",\"textures\":{\"0\":\"test:block/child\",\"item\":\"test:item/tool\"}}");
        put(files, "assets/test/models/item/base.json",
                "{\"textures\":{\"0\":\"test:block/parent\",\"1\":\"test:block/parent2\"}}");

        ItemAtlas.convert(files, "1.21.1", "1.21.11");
        JsonObject wrapper = JsonParser.parseString(new String(
                files.get("assets/test/models/item/universalcraft/mixed.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        assertEquals("test:item/universalcraft/block/child", wrapper.getAsJsonObject("textures").get("0").getAsString());
        assertEquals("test:item/universalcraft/block/parent2", wrapper.getAsJsonObject("textures").get("1").getAsString());
    }

    @Test
    void palettedSpriteTurnsAllBlockModelMixedAndCopiesSource() {
        Map<String, byte[]> files = map();
        put(files, "assets/test/items/pattern.json",
                "{\"model\":{\"type\":\"model\",\"model\":\"test:item/pattern\"}}");
        put(files, "assets/test/models/item/pattern.json",
                "{\"textures\":{\"0\":\"test:block/stone\",\"1\":\"test:block/pattern_blue\"}}");
        put(files, "assets/test/items/trigger.json",
                "{\"model\":{\"type\":\"model\",\"model\":\"test:item/trigger\"}}");
        put(files, "assets/test/models/item/trigger.json",
                "{\"textures\":{\"0\":\"test:item/tool\",\"1\":\"test:block/pattern_blue\"}}");
        put(files, "assets/minecraft/atlases/blocks.json",
                "{\"sources\":[{\"type\":\"minecraft:paletted_permutations\","
                        + "\"textures\":[\"test:block/pattern\"],\"palette_key\":\"minecraft:key\","
                        + "\"permutations\":{\"blue\":\"minecraft:palette\"}}]}");

        ItemAtlas.convert(files, "1.21.1", "1.21.11");
        assertTrue(files.containsKey("assets/test/models/item/universalcraft/pattern.json"));
        assertTrue(files.containsKey("assets/minecraft/atlases/items.json"));
        assertFalse(files.containsKey("assets/test/models/item/universalcraft/trigger.json"));
    }

    @Test
    void unusedPalettedSpriteLeavesMapUnchanged() {
        Map<String, byte[]> files = map();
        put(files, "assets/test/items/block.json",
                "{\"model\":{\"type\":\"model\",\"model\":\"test:item/block\"}}");
        put(files, "assets/test/models/item/block.json",
                "{\"textures\":{\"0\":\"test:block/pattern_blue\"}}");
        put(files, "assets/minecraft/atlases/blocks.json",
                "{\"sources\":[{\"type\":\"minecraft:paletted_permutations\","
                        + "\"textures\":[\"test:block/pattern\"],\"permutations\":{\"blue\":\"minecraft:palette\"}}]}");
        Map<String, byte[]> before = new LinkedHashMap<>(files);
        ItemAtlas.convert(files, "1.21.1", "1.21.11");
        assertEquals(before, files);
    }

    @Test
    void malformedPalettedSourcesAreSkipped() {
        Map<String, byte[]> files = map();
        put(files, "assets/test/items/mixed.json",
                "{\"model\":{\"type\":\"model\",\"model\":\"test:item/mixed\"}}");
        put(files, "assets/test/models/item/mixed.json",
                "{\"textures\":{\"0\":\"test:block/a\",\"1\":\"test:item/a\"}}");
        put(files, "assets/minecraft/atlases/blocks.json",
                "{\"sources\":[{\"type\":\"minecraft:paletted_permutations\",\"permutations\":{\"blue\":\"x\"}},"
                        + "{\"type\":\"minecraft:paletted_permutations\",\"textures\":\"wrong\",\"permutations\":{\"blue\":\"x\"}},"
                        + "{\"type\":\"minecraft:paletted_permutations\",\"textures\":[\"test:block/pattern\"],"
                        + "\"permutations\":[]}]}");

        ItemAtlas.convert(files, "1.21.1", "1.21.11");
        assertTrue(files.containsKey("assets/test/models/item/universalcraft/mixed.json"));
    }
}
