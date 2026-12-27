package dev.universalcraft.shim;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import net.minecraft.client.renderer.RenderPipelines;

/**
 * RenderSystem's blend function as GUI code before 1.21.5 set it around its draws (rules in gui3.rules). The blend
 * is now part of each draw's pipeline, so the function set last is kept here and the old-style draws (GuiDraw's
 * blits, GuiImmediate) pick the GUI pipeline that blends that way.
 *
 * <p>Only the colour factors are compared. The GUI is drawn into the main render target, whose alpha channel is never
 * shown, so the alpha factors (the last two of blendFuncSeparate) change nothing visible. Three colour functions
 * have a GUI pipeline: the default one (src alpha, 1 - src alpha), the inverting one of the crosshair and the attack
 * indicator (1 - dst colour, 1 - src colour) and premultiplied alpha (1, 1 - src alpha). A draw under any other
 * function fails with a message saying so, rather than being drawn with the wrong blending.
 */
public final class GuiBlend {
    private GuiBlend() {}

    /** The colour factors set last, by name ("SRC_ALPHA/ONE_MINUS_SRC_ALPHA" is the default). */
    private static String function = GuiBlendNames.DEFAULT;

    public static void blendFuncSeparate(SourceFactor srcColor, DestFactor dstColor, SourceFactor srcAlpha, DestFactor dstAlpha) {
        function = srcColor.name() + "/" + dstColor.name();
    }

    public static void blendFunc(SourceFactor src, DestFactor dst) { function = src.name() + "/" + dst.name(); }

    /** blendFuncSeparate(int...) with GL constants. */
    public static void blendFuncSeparateGl(int srcColor, int dstColor, int srcAlpha, int dstAlpha) {
        function = GuiBlendNames.gl(srcColor) + "/" + GuiBlendNames.gl(dstColor);
    }

    public static void blendFuncGl(int src, int dst) { function = GuiBlendNames.gl(src) + "/" + GuiBlendNames.gl(dst); }

    public static void defaultBlendFunc() { function = GuiBlendNames.DEFAULT; }

    /** Back to the default, as the game left it at the start of every frame. */
    static void reset() { function = GuiBlendNames.DEFAULT; }

    static boolean isDefault() { return GuiBlendNames.DEFAULT.equals(function); }

    /** The GUI pipeline for a textured draw under the current blend function. */
    public static RenderPipeline textured() {
        return switch (GuiBlendNames.kind(function)) {
            case GuiBlendNames.TRANSLUCENT -> RenderPipelines.GUI_TEXTURED;
            case GuiBlendNames.INVERT -> RenderPipelines.CROSSHAIR;
            case GuiBlendNames.PREMULTIPLIED -> RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA;
            default -> throw GuiBlendNames.unsupported(function, "a textured");
        };
    }

    /** The GUI pipeline for an untextured (coloured) draw under the current blend function. */
    public static RenderPipeline untextured() {
        return switch (GuiBlendNames.kind(function)) {
            case GuiBlendNames.TRANSLUCENT -> RenderPipelines.GUI;
            case GuiBlendNames.INVERT -> RenderPipelines.GUI_INVERT;
            default -> throw GuiBlendNames.unsupported(function, "an untextured");
        };
    }
}
