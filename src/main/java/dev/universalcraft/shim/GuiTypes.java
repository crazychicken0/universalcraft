package dev.universalcraft.shim;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** RenderType's GUI types, gone since 1.21.6, as the pipelines GuiGraphics now takes (rules in gui.rules). */
public final class GuiTypes {
    private GuiTypes() {}

    private static final RenderType GUI = new GuiRenderType("gui", RenderPipelines.GUI);
    private static final RenderType TEXT_HIGHLIGHT = new GuiRenderType("gui_text_highlight", RenderPipelines.GUI_TEXT_HIGHLIGHT);
    private static final RenderType NAUSEA = new GuiRenderType("gui_nausea_overlay", RenderPipelines.GUI_NAUSEA_OVERLAY);
    private static final RenderType TEXTURED = new GuiRenderType("gui_textured", RenderPipelines.GUI_TEXTURED);
    private static final RenderType OPAQUE = new GuiRenderType("gui_opaque_textured_background", RenderPipelines.GUI_OPAQUE_TEXTURED_BACKGROUND);

    // gui(), guiOverlay() and guiGhostRecipeOverlay() differed only in depth, which GUI drawing no longer has
    public static RenderType gui() { return GUI; }
    public static RenderType guiOverlay() { return GUI; }
    public static RenderType guiGhostRecipeOverlay() { return GUI; }
    public static RenderType guiTextHighlight() { return TEXT_HIGHLIGHT; }
    public static RenderType guiNauseaOverlay() { return NAUSEA; }
    // the texture is given to GuiGraphics along with the type, so the type itself need not carry it
    public static RenderType guiTextured(ResourceLocation texture) { return TEXTURED; }
    public static RenderType guiTexturedOverlay(ResourceLocation texture) { return TEXTURED; }
    public static RenderType guiOpaqueTexturedBackground(ResourceLocation texture) { return OPAQUE; }

    /** The pipeline an old GUI render type stands for; anything else cannot be drawn by GuiGraphics now. */
    public static RenderPipeline pipelineOf(RenderType type) {
        if (type instanceof GuiRenderType gui) return gui.pipeline();
        throw new UnsupportedOperationException("GuiGraphics can no longer draw with " + type + "; only GUI pipelines");
    }
}
