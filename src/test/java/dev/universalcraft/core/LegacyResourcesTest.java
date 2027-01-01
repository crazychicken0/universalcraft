package dev.universalcraft.core;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LegacyResourcesTest {
    private static Map<String, byte[]> files(String... pairs) {
        Map<String, byte[]> out = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) out.put(pairs[i], pairs[i + 1].getBytes(StandardCharsets.UTF_8));
        return out;
    }

    @Test
    void langFilesBecomeJsonAndKeepTheirKeys() {
        var out = new LegacyResources(t -> true).convert(files("assets/m/lang/en_US.lang", "# c\r\ntile.a.name=A = B\r\n\r\nbad\r\n"));
        var json = Converter.json(out.get("assets/m/lang/en_us.json"));
        assertEquals(1, json.size());
        assertEquals("A = B", json.get("tile.a.name").getAsString());
    }

    @Test
    void blockstatesModelsAndTexturesMove() {
        LegacyResources r = new LegacyResources(t -> t.equals("block/acacia_log") || t.equals("block/light_gray_wool"));
        var out = r.convert(files(
                "assets/m/blockstates/a.json", "{\"variants\":{\"normal\":{\"model\":\"m:a\"},\"f=1\":[{\"model\":\"m:b\",\"y\":90}]}}",
                "assets/m/models/block/a.json", "{\"textures\":{\"l\":\"blocks/log_acacia\",\"w\":\"minecraft:blocks/wool_colored_silver\",\"o\":\"m:blocks/x\",\"p\":\"#l\"}}",
                "assets/m/textures/blocks/x.png", "png"));
        var variants = Converter.json(out.get("assets/m/blockstates/a.json")).getAsJsonObject("variants");
        assertEquals("m:block/a", variants.getAsJsonObject("").get("model").getAsString());
        assertEquals("m:block/b", variants.getAsJsonArray("f=1").get(0).getAsJsonObject().get("model").getAsString());
        var textures = Converter.json(out.get("assets/m/models/block/a.json")).getAsJsonObject("textures");
        assertEquals("minecraft:block/acacia_log", textures.get("l").getAsString());
        assertEquals("minecraft:block/light_gray_wool", textures.get("w").getAsString());
        assertEquals("m:block/x", textures.get("o").getAsString());
        assertEquals("#l", textures.get("p").getAsString());
        assertTrue(out.containsKey("assets/m/textures/block/x.png"));
        assertTrue(r.problems.isEmpty(), r.problems.toString());
    }

    @Test
    void inventoryUsesMetadataZeroForMissingColourSlotsOnTheSameParentOnly() {
        String state = """
                {"forge_marker":1,"defaults":{"model":"demo:door"},"variants":{
                  "colour":{"0":{"textures":{"cloth":"blocks/wool_colored_white","trim":"blocks/gold_block"}},
                            "1":{"textures":{"cloth":"blocks/wool_colored_red"}}}}}
                """;
        var out = new LegacyResources(t -> true).convert(files(
                "assets/demo/models/item/door.json", "{\"parent\":\"demo:block/door\",\"textures\":{\"trim\":\"blocks/iron_block\"}}",
                "assets/demo/blockstates/door.json", state,
                "assets/demo/blockstates/other.json", state,
                "assets/demo/models/item/other.json", "{\"parent\":\"demo:block/other\"}"));
        var item = Converter.json(out.get("assets/demo/models/item/door.json"));
        assertEquals("minecraft:block/white_wool", item.getAsJsonObject("textures").get("cloth").getAsString());
        assertEquals("minecraft:block/iron_block", item.getAsJsonObject("textures").get("trim").getAsString());
        assertEquals("{\"parent\":\"demo:block/other\"}", Converter.json(out.get("assets/demo/models/item/other.json")).toString());
    }

    @Test
    void missingPreParentCanUseTheCorrespondingBlockModel() {
        var out = new LegacyResources(t -> true).convert(files(
                "assets/demo/models/item/counter.json", "{\"parent\":\"demo:block/counter_pre\"}",
                "assets/demo/models/block/counter.json", "{}",
                "assets/demo/models/item/valid.json", "{\"parent\":\"demo:block/valid_pre\"}",
                "assets/demo/models/block/valid_pre.json", "{}",
                "assets/demo/models/block/valid.json", "{}"));
        assertEquals("demo:block/counter", Converter.json(out.get("assets/demo/models/item/counter.json")).get("parent").getAsString());
        assertEquals("demo:block/valid_pre", Converter.json(out.get("assets/demo/models/item/valid.json")).get("parent").getAsString());
        assertEquals("item_frame", LegacyResources.flattened("itemframe_background"));
        assertEquals("fire_0", LegacyResources.flattened("fire_layer_0"));
    }

    @Test
    void whatCannotBeTranslatedIsNamed() {
        LegacyResources r = new LegacyResources(t -> false);
        r.convert(files("assets/m/blockstates/a.json", "{\"forge_marker\":1}",
                "assets/m/models/block/a.json", "{\"textures\":{\"a\":\"blocks/gone\"}}"));
        assertEquals(2, r.problems.size(), r.problems.toString());
    }

    @Test
    void forgeBlockstateDefaultsAndTextures() {
        var out = new LegacyResources(t -> true).convert(files("assets/m/blockstates/a.json", """
                {"forge_marker":1,"defaults":{"model":"m:table","textures":{"0":"blocks/planks_oak"}},
                 "variants":{"inventory":[{}],"facing=north":{"y":90}}}"""));
        var v = Converter.json(out.get("assets/m/blockstates/a.json")).getAsJsonObject("variants").getAsJsonObject("facing=north");
        assertEquals(90, v.get("y").getAsInt());
        String model = v.get("model").getAsString();
        assertTrue(model.startsWith("m:block/uc_generated/"), model);
        var made = Converter.json(out.get("assets/m/models/" + model.substring(2) + ".json"));
        assertEquals("m:block/table", made.get("parent").getAsString());
        assertEquals("minecraft:block/oak_planks", made.getAsJsonObject("textures").get("0").getAsString());
        assertTrue(out.containsKey("assets/m/items/a.json"));
    }
    @Test
    void renamedGameTextures() {
        assertEquals("dark_oak_log_top", LegacyResources.flattened("log_big_oak_top"));
        assertEquals("oak_planks", LegacyResources.flattened("planks_oak"));
        assertEquals("polished_diorite", LegacyResources.flattened("stone_diorite_smooth"));
        assertEquals("light_gray_shulker_box", LegacyResources.flattened("shulker_top_silver"));
        assertEquals("oak_leaves", LegacyResources.flattened("leaves_oak"));
        assertEquals("cyan_terracotta", LegacyResources.flattened("hardened_clay_stained_cyan"));
        assertEquals("glass_pane_top", LegacyResources.flattened("glass_pane_top"));
        assertEquals("iron_block", LegacyResources.flattened("iron_block"));
    }

    @Test
    void blocksWithoutItemModelsFallBackToFirstBlockstateVariant() {
        var out = new LegacyResources(t -> true).convert(files(
                "assets/m/blockstates/couch.json", """
                        {"forge_marker":1,"defaults":{"model":"m:couch"},
                         "variants":{"colour":{"0":{"textures":{"couch":"blocks/wool_colored_white"}},"1":{"textures":{"couch":"blocks/wool_colored_orange"}}}}}""",
                "assets/m/blockstates/lamp.json", """
                        {"variants":{"colour=0,up=false":{"model":"m:lamp_white"},"colour=1,up=false":{"model":"m:lamp_orange"}}}"""));
        var couchDef = Converter.json(out.get("assets/m/items/couch.json"));
        assertEquals("m:item/couch", couchDef.getAsJsonObject("model").get("model").getAsString());
        var couchModel = Converter.json(out.get("assets/m/models/item/couch.json"));
        assertTrue(couchModel.get("parent").getAsString().startsWith("m:block/uc_generated/couch_"), couchModel.toString());
        var lampDef = Converter.json(out.get("assets/m/items/lamp.json"));
        assertEquals("m:item/lamp", lampDef.getAsJsonObject("model").get("model").getAsString());
        var lampModel = Converter.json(out.get("assets/m/models/item/lamp.json"));
        assertEquals("m:block/lamp_white", lampModel.get("parent").getAsString());
    }
}
