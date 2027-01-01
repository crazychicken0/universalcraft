package dev.universalcraft.core;

import com.google.gson.JsonObject;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;

/** An original two-layer icon for mods that relied on the removed, tinted spawn egg template. */
final class OldEggModels {
    private OldEggModels() {}

    // A shaded shell and a separate mask for the second colour. Each row is one sprite pixel high.
    private static final String[] ICON = {
            "................",
            "......####......",
            ".....#++++#.....",
            "....#++oo++#....",
            "....#++oo++#....",
            "...#+++++++:#...",
            "...#+oo++++:#...",
            "..#++ooo++oo:#..",
            "..#++oo+++oo:#..",
            "..#++++++++::#..",
            "..#++++oo++::#..",
            "..#:+++oo+:::#..",
            "...#::++++::#...",
            "....#::::::#....",
            ".....######.....",
            "................"
    };

    static void define(Map<String, byte[]> files, String namespace, JsonObject definition) {
        if (files.containsKey("assets/minecraft/models/item/template_spawn_egg.json")) return;
        String root = "assets/" + namespace + "/";
        String model = "item/universalcraft/speckled_egg";
        String sprite = namespace + ":" + model;
        files.computeIfAbsent(root + "models/" + model + ".json", ignored -> {
            JsonObject generated = new JsonObject(), textures = new JsonObject();
            generated.addProperty("parent", "minecraft:item/generated");
            textures.addProperty("layer0", sprite);
            textures.addProperty("layer1", sprite + "_spots");
            generated.add("textures", textures);
            return Converter.bytes(generated);
        });
        files.computeIfAbsent(root + "textures/" + model + ".png", ignored -> sprite(false));
        files.computeIfAbsent(root + "textures/" + model + "_spots.png", ignored -> sprite(true));
        definition.addProperty("model", sprite);
    }

    private static byte[] sprite(boolean spots) {
        BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < ICON.length; y++) {
            for (int x = 0; x < ICON[y].length(); x++) {
                char pixel = ICON[y].charAt(x);
                if (pixel == '.' || spots && pixel != 'o') continue;
                int grey = pixel == '#' ? 100 : pixel == ':' ? 175 : 255;
                image.setRGB(x, y, 0xff000000 | grey * 0x010101);
            }
        }
        var data = new ByteArrayOutputStream();
        try {
            ImageIO.write(image, "png", data);
            return data.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
