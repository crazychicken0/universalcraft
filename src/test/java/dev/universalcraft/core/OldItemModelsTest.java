package dev.universalcraft.core;

import com.google.gson.JsonObject;
import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class OldItemModelsTest {
    private final Map<String, byte[]> files = new HashMap<>();

    private void put(String path, String json) {
        files.put("assets/" + path, json.getBytes(StandardCharsets.UTF_8));
    }

    private JsonObject convert(String id, String json) {
        String path = "demo/models/item/" + id + ".json";
        put(path, json);
        var definition = new JsonObject();
        definition.addProperty("type", "minecraft:model");
        definition.addProperty("model", "demo:item/" + id);
        OldItemModels.adapt(files, "assets/" + path, "demo", id, definition);
        return definition;
    }

    @Test
    void specialChestUsesTheVariantTextureAndRetainsOtherAtlasSources() {
        put("minecraft/atlases/chests.json", """
                {"sources":[{"type":"directory","source":"chest_variants","prefix":"chest_variants/"}]}
                """);
        put("demo/textures/chest_variants/dark_oak/trap.png", "");
        String original = "{\"parent\":\"builtin/entity\"}";
        var trapped = convert("trapped_dark_oak_chest", original);
        assertEquals("minecraft:special", trapped.get("type").getAsString());
        assertEquals("demo:item/trapped_dark_oak_chest", trapped.get("base").getAsString());
        var chest = trapped.getAsJsonObject("model");
        assertEquals("minecraft:chest", chest.get("type").getAsString());
        assertEquals("demo:universalcraft/trapped_dark_oak_chest", chest.get("texture").getAsString());
        var sources = Converter.json(files.get("assets/minecraft/atlases/chests.json")).getAsJsonArray("sources");
        assertEquals(2, sources.size());
        assertEquals("demo:chest_variants/dark_oak/trap", sources.get(1).getAsJsonObject().get("resource").getAsString());
        assertEquals("demo:entity/chest/universalcraft/trapped_dark_oak_chest", sources.get(1).getAsJsonObject().get("sprite").getAsString());
        assertEquals("minecraft:model", convert("dark_oak_chest", original).get("type").getAsString());
    }

    @Test
    void bareEggTemplateGetsSeparateTintLayersAndAuthoredModelsStayIntact() throws IOException {
        var egg = convert("bird_spawn_egg", "{\"parent\":\"item/template_spawn_egg\"}");
        String path = "item/universalcraft/speckled_egg";
        assertEquals("demo:" + path, egg.get("model").getAsString());
        var textures = Converter.json(files.get("assets/demo/models/" + path + ".json")).getAsJsonObject("textures");
        assertEquals("demo:" + path, textures.get("layer0").getAsString());
        assertEquals("demo:" + path + "_spots", textures.get("layer1").getAsString());
        var shell = ImageIO.read(new ByteArrayInputStream(files.get("assets/demo/textures/" + path + ".png")));
        var spots = ImageIO.read(new ByteArrayInputStream(files.get("assets/demo/textures/" + path + "_spots.png")));
        assertEquals(16, shell.getWidth());
        assertEquals(16, spots.getHeight());
        assertEquals(0, shell.getRGB(0, 0));
        assertEquals(-1, shell.getRGB(7, 5));
        assertEquals(0, spots.getRGB(7, 5));
        assertEquals(-1, spots.getRGB(7, 4));

        var custom = convert("custom_spawn_egg", """
                {"parent":"item/template_spawn_egg","textures":{"layer0":"demo:item/own"}}
                """);
        assertEquals("demo:item/custom_spawn_egg", custom.get("model").getAsString());
    }

    @Test
    void oldFarmlandDirtSlotSuppliesTheIndentedCubesSidesAndBottom() {
        put("demo/models/block/soil.json", """
                {"parent":"minecraft:block/template_farmland","textures":{"dirt":"demo:block/dirt","top":"demo:block/raked"}}
                """);
        convert("soil", "{\"parent\":\"demo:block/soil\"}");
        var block = Converter.json(files.get("assets/demo/models/block/soil.json"));
        assertEquals("minecraft:block/template_cube_bottom_top_indented", block.get("parent").getAsString());
        var textures = block.getAsJsonObject("textures");
        assertEquals("demo:block/dirt", textures.get("bottom").getAsString());
        assertEquals("demo:block/dirt", textures.get("side").getAsString());
        assertEquals("demo:block/raked", textures.get("top").getAsString());
    }

    @Test
    void headsUseTheModSkinAndFlagsRetainTheirDye() {
        put("demo/textures/entity/spider_head.png", "");
        var head = convert("spider_head", "{\"parent\":\"minecraft:item/template_skull\"}");
        assertEquals("minecraft:head", head.getAsJsonObject("model").get("type").getAsString());
        assertEquals("demo:spider_head", head.getAsJsonObject("model").get("texture").getAsString());
        assertEquals("skeleton", head.getAsJsonObject("model").get("kind").getAsString());

        put("demo/textures/entity/banner/flags/base.png", "");
        var flag = convert("flag_light_blue", "{\"parent\":\"demo:item/flag_black\"}");
        assertEquals("minecraft:banner", flag.getAsJsonObject("model").get("type").getAsString());
        assertEquals("light_blue", flag.getAsJsonObject("model").get("color").getAsString());
    }

    @Test
    void selectsInventoryGeometrySeparatelyFromTheHeldModel() {
        var result = convert("flute", """
                {"loader":"neoforge:separate_transforms","base":{"parent":"demo:item/flute_held"},
                 "perspectives":{"gui":{"parent":"demo:item/flute_gui"}}}
                """);
        assertEquals("minecraft:display_context", result.get("property").getAsString());
        assertEquals("demo:item/flute_held", result.getAsJsonObject("fallback").get("model").getAsString());
        var entry = result.getAsJsonArray("cases").get(0).getAsJsonObject();
        assertEquals("gui", entry.get("when").getAsString());
        assertEquals("demo:item/flute_gui", entry.getAsJsonObject("model").get("model").getAsString());
        assertFalse(result.has("model"));
    }

    @Test
    void skipsParticleOnlyBlockAndPreservesDisplayOfAnEntityItem() {
        put("demo/models/block/jar.json", "{\"textures\":{\"particle\":\"demo:block/jar\"}}");
        put("demo/models/block/jar_model.json", "{\"elements\":[{}]}");
        convert("jar", "{\"parent\":\"builtin/entity\",\"display\":{\"gui\":{}}}");
        var item = Converter.json(files.get("assets/demo/models/item/jar.json"));
        assertEquals("demo:block/jar_model", item.get("parent").getAsString());
        assertEquals("{}", item.getAsJsonObject("display").get("gui").toString());
    }
}
