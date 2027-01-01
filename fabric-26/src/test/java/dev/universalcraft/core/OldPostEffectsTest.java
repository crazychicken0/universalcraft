package dev.universalcraft.core;

import com.mojang.serialization.JsonOps;
import net.minecraft.client.renderer.PostChainConfig;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OldPostEffectsTest {
    private static final String SOURCE = "assets/demo/shaders/post/night.json";
    private static final String TARGET = "assets/demo/post_effect/night.json";
    private static final String FRAGMENT = "assets/demo/shaders/post/night.fsh";

    private static byte[] chain(String pass) {
        return """
                {"targets":["swap"],"passes":[
                  {"intarget":"minecraft:main","outtarget":"swap",%s},
                  {"name":"blit","intarget":"swap","outtarget":"minecraft:main"}]}
                """.formatted(pass).getBytes(StandardCharsets.UTF_8);
    }

    private static Map<String, byte[]> custom() {
        var files = new HashMap<String, byte[]>();
        files.put(SOURCE, chain("\"name\":\"demo:night\""));
        files.put("assets/demo/shaders/program/night.json", """
                {"vertex":"sobel","fragment":"demo:night","samplers":[{"name":"DiffuseSampler"}],
                 "uniforms":[{"name":"InSize"}],"blend":{"func":"add","srcrgb":"one","dstrgb":"zero"}}
                """.getBytes(StandardCharsets.UTF_8));
        files.put("assets/demo/shaders/program/night.fsh", """
                #version 150
                uniform sampler2D DiffuseSampler;
                in vec2 texCoord;
                in vec2 oneTexel;
                uniform vec2 InSize;
                out vec4 fragColor;
                void main() { fragColor = texture(DiffuseSampler, texCoord + oneTexel); }
                """.getBytes(StandardCharsets.UTF_8));
        return files;
    }

    @Test
    void migratesOneSamplerSobelChainAndRetainsTheFragmentBody() {
        var files = custom();
        var originals = Map.copyOf(files);
        OldPostEffects.convert(files);
        originals.forEach((path, data) -> assertSame(data, files.get(path)));
        var chain = PostChainConfig.CODEC.parse(JsonOps.INSTANCE, Converter.json(files.get(TARGET))).getOrThrow();
        assertEquals(2, chain.passes().size());
        assertEquals("demo:post/night", chain.passes().getFirst().fragmentShaderId().toString());
        assertEquals("minecraft:post/blit", chain.passes().getLast().fragmentShaderId().toString());
        String translated = new String(files.get(FRAGMENT), StandardCharsets.UTF_8);
        assertTrue(translated.startsWith("#version 330"));
        assertTrue(translated.contains("uniform SamplerInfo"));
        assertTrue(translated.contains("#define oneTexel (1.0 / InSize)"));
        assertTrue(translated.contains("texture(DiffuseSampler, texCoord + oneTexel)"));
    }

    @Test
    void colorMatrixCompensatesForTheNewFixedSaturation() {
        for (double saturation : new double[] {0.2, 1.4, 1.8}) {
            var files = new HashMap<String, byte[]>();
            files.put(SOURCE, chain("""
                    "name":"color_convolve","uniforms":[{"name":"Saturation","values":[%s]}]
                    """.formatted(saturation)));
            OldPostEffects.convert(files);
            var json = Converter.json(files.get(TARGET));
            var chain = PostChainConfig.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
            assertEquals("minecraft:post/color_convolve", chain.passes().getFirst().fragmentShaderId().toString());
            var matrix = json.getAsJsonArray("passes").get(0).getAsJsonObject()
                    .getAsJsonObject("uniforms").getAsJsonArray("ColorConfig");
            double[] rgb = {0.75, 0.3, 0.25}, mixed = new double[3];
            for (int i = 0; i < 3; i++) {
                var values = matrix.get(i).getAsJsonObject().getAsJsonArray("value");
                for (int j = 0; j < 3; j++) mixed[i] += rgb[j] * values.get(j).getAsDouble();
            }
            double gray = 0.3 * rgb[0] + 0.59 * rgb[1] + 0.11 * rgb[2];
            double newGray = 0.3 * mixed[0] + 0.59 * mixed[1] + 0.11 * mixed[2];
            for (int i = 0; i < 3; i++) {
                assertEquals(gray + saturation * (rgb[i] - gray), newGray + 1.8 * (mixed[i] - newGray), 1e-6);
            }
        }
    }

    @Test
    void keepsModernDefinitionsAndSkipsUnsupportedPrograms() {
        var files = custom();
        byte[] own = "{}".getBytes(StandardCharsets.UTF_8);
        files.put(TARGET, own);
        OldPostEffects.convert(files);
        assertSame(own, files.get(TARGET));
        assertFalse(files.containsKey(FRAGMENT));
        files.remove(TARGET);
        files.put("assets/demo/shaders/program/night.fsh", "#version 150\nuniform float Time;".getBytes(StandardCharsets.UTF_8));
        OldPostEffects.convert(files);
        assertFalse(files.containsKey(TARGET));
        assertFalse(files.containsKey(FRAGMENT));
    }
}
