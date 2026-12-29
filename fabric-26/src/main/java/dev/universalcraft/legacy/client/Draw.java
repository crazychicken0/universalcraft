package dev.universalcraft.legacy.client;

import dev.universalcraft.legacy.Legacy;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;

/**
 * What the drawing calls of 1.12.2 act on: the game's own GUI extractor, with the texture and colour they had bound.
 * Old screens draw at once; here every draw is recorded for the frame, in the same order.
 */
public final class Draw {
    static GuiGraphicsExtractor graphics;
    static Identifier texture;
    static int color = -1;
    static int depth;

    static void begin(GuiGraphicsExtractor g) {
        graphics = g;
        texture = null;
        color = -1;
        depth = 0;
    }

    static void end() {
        while (depth > 0) pop();
        graphics = null;
        color = -1;
    }

    static void push() {
        if (graphics == null) return;
        graphics.pose().pushMatrix();
        depth++;
    }

    static void pop() {
        if (graphics == null || depth == 0) return;
        graphics.pose().popMatrix();
        depth--;
    }

    static void blit(int x, int y, float u, float v, int width, int height, int regionWidth, int regionHeight, int textureWidth, int textureHeight) {
        if (graphics == null || texture == null) return;
        graphics.blit(GuiPipeline.TEXTURED, texture, x, y, u, v, width, height, regionWidth, regionHeight, textureWidth, textureHeight, color);
    }

    /** 1.12.2 colours of text have no alpha and mean opaque. */
    static int opaque(int argb) {
        return (argb & 0xFC000000) == 0 ? argb | 0xFF000000 : argb;
    }

    static void failed(String what, Throwable error) {
        Legacy.unsupported(what + " (" + error + ")");
    }
}
