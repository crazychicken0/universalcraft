package dev.universalcraft.core;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnimationMetadataTest {
    private static final String SHEET = "assets/example/textures/block/lantern.png.mcmeta";

    @Test
    void emptyFrameListLetsTheLoaderEnumerateTheSheet() {
        byte[] original = """
                {"animation":{"frametime":6,"interpolate":true,"frames":[]},"texture":{"blur":true}}
                """.getBytes(StandardCharsets.UTF_8);
        var expected = Converter.json("""
                {"animation":{"frametime":6,"interpolate":true},"texture":{"blur":true}}
                """.getBytes(StandardCharsets.UTF_8));
        for (String file : List.of(SHEET, "resourcepacks/alternate/" + SHEET)) {
            byte[] converted = Converter.animationMetadata(file, original);
            assertEquals(expected, Converter.json(converted));
            assertSame(converted, Converter.animationMetadata(file, converted));
        }
        assertTrue(Converter.json(original).getAsJsonObject("animation").has("frames"));
        assertSame(original, Converter.animationMetadata("pack.mcmeta", original));
    }

    @Test
    void explicitOrderAndTimingsAndUnrelatedMetadataStayByteIdentical() {
        for (String json : List.of(
                "{\"animation\":{\"frames\":[0,2,{\"index\":1,\"time\":4},2]}}",
                "{\"animation\":{\"frames\":[1]}}",
                "{\"animation\":{\"frametime\":6}}",
                "{\"other\":{\"frames\":[]}}",
                "{\"animation\":{\"frames\":false}}",
                "{")) {
            byte[] original = json.getBytes(StandardCharsets.UTF_8);
            assertSame(original, Converter.animationMetadata(SHEET, original));
        }
    }
}
