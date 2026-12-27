package dev.universalcraft.shim;

import com.mojang.renderpearl.api.pipeline.BlendFactor;
import net.minecraft.client.gui.GuiPipeline;

/**
 * GuiBlend for 26.4: GlStateManager's SourceFactor and DestFactor are one BlendFactor here, and the pipelines are
 * GuiPipelines. See the 1.21.10 class for why only the colour factors count.
 */
public final class GuiBlend {
    private GuiBlend() {}

    private static String function = GuiBlendNames.DEFAULT;

    public static void blendFuncSeparate(BlendFactor srcColor, BlendFactor dstColor, BlendFactor srcAlpha, BlendFactor dstAlpha) {
        function = srcColor.name() + "/" + dstColor.name();
    }

    public static void blendFunc(BlendFactor src, BlendFactor dst) { function = src.name() + "/" + dst.name(); }

    public static void blendFuncSeparateGl(int srcColor, int dstColor, int srcAlpha, int dstAlpha) {
        function = GuiBlendNames.gl(srcColor) + "/" + GuiBlendNames.gl(dstColor);
    }

    public static void blendFuncGl(int src, int dst) { function = GuiBlendNames.gl(src) + "/" + GuiBlendNames.gl(dst); }

    public static void defaultBlendFunc() { function = GuiBlendNames.DEFAULT; }

    static void reset() { function = GuiBlendNames.DEFAULT; }

    static boolean isDefault() { return GuiBlendNames.DEFAULT.equals(function); }

    public static GuiPipeline textured() {
        return switch (GuiBlendNames.kind(function)) {
            case GuiBlendNames.TRANSLUCENT -> GuiPipeline.TEXTURED;
            case GuiBlendNames.INVERT -> GuiPipeline.CROSSHAIR;
            case GuiBlendNames.PREMULTIPLIED -> GuiPipeline.TEXTURED_PREMULTIPLIED_ALPHA;
            default -> throw GuiBlendNames.unsupported(function, "a textured");
        };
    }

    public static GuiPipeline untextured() {
        return switch (GuiBlendNames.kind(function)) {
            case GuiBlendNames.TRANSLUCENT -> GuiPipeline.DEFAULT;
            case GuiBlendNames.INVERT -> GuiPipeline.INVERT;
            default -> throw GuiBlendNames.unsupported(function, "an untextured");
        };
    }
}
