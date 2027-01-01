package dev.universalcraft.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** The 1.21.1 main-to-swap chain followed by a plain blit. Leave other passes and shader interfaces alone. */
final class OldPostEffects {
    private static final Pattern EFFECT = Pattern.compile("assets/([a-z0-9_.-]+)/shaders/post/([a-z0-9_./-]+)\\.json");
    private static final Pattern HEADER = Pattern.compile(
            "\\A#version 150\\s+uniform sampler2D DiffuseSampler;\\s+in vec2 texCoord;\\s+in vec2 oneTexel;"
                    + "\\s+(?:uniform vec2 InSize;\\s+)?out vec4 fragColor;");
    private static final Pattern EXTRA_DECLARATION = Pattern.compile(
            "(?m)^\\s*(?:uniform|in|out|layout|#\\s*(?:include|moj_import|extension|version))\\b");
    private static final String MODERN_HEADER = """
            #version 330
            #extension GL_ARB_separate_shader_objects : require
            uniform sampler2D InSampler;
            layout(std140) uniform SamplerInfo { vec2 OutSize; vec2 InSize; };
            layout(location = 0) in vec2 texCoord;
            layout(location = 0) out vec4 fragColor;
            #define DiffuseSampler InSampler
            #define oneTexel (1.0 / InSize)
            """;
    private static final JsonObject BLIT = JsonParser.parseString("""
            {"name":"blit","intarget":"swap","outtarget":"minecraft:main"}
            """).getAsJsonObject();
    private static final JsonObject BLEND = JsonParser.parseString("""
            {"func":"add","srcrgb":"one","dstrgb":"zero"}
            """).getAsJsonObject();
    private static final JsonArray TARGETS = JsonParser.parseString("[\"swap\"]").getAsJsonArray();
    private static final JsonArray SAMPLERS = JsonParser.parseString("[{\"name\":\"DiffuseSampler\"}]").getAsJsonArray();
    private static final Set<String> SOBEL_UNIFORMS = Set.of("ProjMat", "InSize", "OutSize");

    private OldPostEffects() {}

    static void convert(Map<String, byte[]> files) {
        for (String name : List.copyOf(files.keySet())) {
            var match = EFFECT.matcher(name);
            if (!match.matches() || match.group(1).equals("minecraft")) continue;
            String root = "assets/" + match.group(1) + "/";
            String target = root + "post_effect/" + match.group(2) + ".json";
            if (files.containsKey(target)) continue;
            try {
                JsonObject old = Converter.json(files.get(name));
                JsonArray passes = old.getAsJsonArray("passes");
                if (old.size() != 2 || !TARGETS.equals(old.get("targets"))
                        || passes.size() != 2 || !BLIT.equals(passes.get(1))) continue;
                JsonObject pass = passes.get(0).getAsJsonObject();
                if (!"minecraft:main".equals(pass.get("intarget").getAsString())
                        || !"swap".equals(pass.get("outtarget").getAsString())) continue;
                String program = pass.get("name").getAsString();
                JsonObject modern = JsonParser.parseString("""
                        {"targets":{"swap":{}},"passes":[
                          {"vertex_shader":"minecraft:core/screentriangle",
                           "inputs":[{"sampler_name":"In","target":"minecraft:main"}],"output":"swap"},
                          {"vertex_shader":"minecraft:core/screentriangle","fragment_shader":"minecraft:post/blit",
                           "inputs":[{"sampler_name":"In","target":"swap"}],"output":"minecraft:main",
                           "uniforms":{"BlitConfig":[{"name":"ColorModulate","type":"vec4","value":[1,1,1,1]}]}}]}
                        """).getAsJsonObject();
                JsonObject first = modern.getAsJsonArray("passes").get(0).getAsJsonObject();
                if (program.equals("color_convolve") || program.equals("minecraft:color_convolve")) {
                    if (!colorMatrix(pass, first)) continue;
                } else {
                    if (pass.size() != 3 || !program.equals(match.group(1) + ":" + match.group(2))) continue;
                    String fragment = root + "shaders/post/" + match.group(2) + ".fsh";
                    if (files.containsKey(fragment)) continue;
                    byte[] translated = fragment(files, root + "shaders/program/" + match.group(2), program);
                    if (translated == null) continue;
                    first.addProperty("fragment_shader", match.group(1) + ":post/" + match.group(2));
                    files.put(fragment, translated);
                }
                files.put(target, Converter.bytes(modern));
            } catch (RuntimeException ignored) {
                // A malformed optional shader must not prevent conversion of the rest of the mod.
            }
        }
    }

    private static byte[] fragment(Map<String, byte[]> files, String path, String program) {
        if (!files.containsKey(path + ".json") || !files.containsKey(path + ".fsh")) return null;
        JsonObject definition = Converter.json(files.get(path + ".json"));
        if (!"sobel".equals(definition.get("vertex").getAsString()) || !BLEND.equals(definition.get("blend"))
                || !program.equals(definition.get("fragment").getAsString())
                || !SAMPLERS.equals(definition.get("samplers"))) return null;
        for (var uniform : definition.getAsJsonArray("uniforms")) {
            if (!SOBEL_UNIFORMS.contains(uniform.getAsJsonObject().get("name").getAsString())) return null;
        }
        String original = new String(files.get(path + ".fsh"), StandardCharsets.UTF_8);
        var header = HEADER.matcher(original);
        if (!header.find()) return null;
        String body = original.substring(header.end());
        if (EXTRA_DECLARATION.matcher(body).find()) return null;
        return (MODERN_HEADER + body).getBytes(StandardCharsets.UTF_8);
    }

    private static boolean colorMatrix(JsonObject pass, JsonObject first) {
        JsonArray uniforms = pass.getAsJsonArray("uniforms");
        if (pass.size() != 4 || uniforms.size() != 1) return false;
        JsonObject saturation = uniforms.get(0).getAsJsonObject();
        JsonArray values = saturation.getAsJsonArray("values");
        if (!"Saturation".equals(saturation.get("name").getAsString()) || values.size() != 1) return false;
        // 26.4 fixes saturation at 1.8 after the matrix. Preserve luma and pre-scale only chroma.
        double scale = values.get(0).getAsDouble() / 1.8;
        if (!Double.isFinite(scale)) return false;
        double[] gray = {0.3, 0.59, 0.11};
        String[] channels = {"RedMatrix", "GreenMatrix", "BlueMatrix"};
        first.addProperty("fragment_shader", "minecraft:post/color_convolve");
        JsonArray matrix = new JsonArray();
        for (int row = 0; row < 3; row++) {
            JsonObject entry = new JsonObject();
            entry.addProperty("name", channels[row]);
            entry.addProperty("type", "vec3");
            JsonArray vector = new JsonArray();
            for (int col = 0; col < 3; col++) vector.add((1 - scale) * gray[col] + (col == row ? scale : 0));
            entry.add("value", vector);
            matrix.add(entry);
        }
        JsonObject config = new JsonObject();
        config.add("ColorConfig", matrix);
        first.add("uniforms", config);
        return true;
    }
}
