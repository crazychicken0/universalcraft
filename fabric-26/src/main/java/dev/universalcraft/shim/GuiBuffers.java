package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.MapRenderer;
import net.minecraft.client.renderer.state.MapRenderState;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

/** The rules of gui4-26.rules for buffer sources of before 26.1; see {@link GuiBufferSource}. */
public final class GuiBuffers {
    private GuiBuffers() {}

    /** GuiGraphics.bufferSource(), since 1.20: the buffers GUI drawing went through. */
    public static RenderBufferSource bufferSource(GuiGraphicsExtractor g) {
        return GuiBufferSource.of(g);
    }

    /**
     * MultiBufferSource.immediate(builder): a buffer source drawing into one builder, each batch with its render type
     * when it ends. Old mods used it with the Tesselator's builder to draw in screens, which is what is translated.
     */
    public static RenderBufferSource immediate(BufferBuilder builder) {
        GuiGraphicsExtractor g = GuiBufferSource.frame();
        if (g == null) throw new IllegalStateException("UniversalCraft: an old mod made an immediate buffer source outside a screen or the HUD; only GUI drawing is translated");
        return GuiBufferSource.immediate(g);
    }

    /** GameRenderer.getMapRenderer(): 26.4 keeps the one map renderer on Minecraft. */
    public static MapRenderer mapRenderer(net.minecraft.client.renderer.GameRenderer gameRenderer) {
        return net.minecraft.client.Minecraft.getInstance().getMapRenderer();
    }

    /**
     * MapRenderer.render(pose, buffers, mapId, data, active, light) of before 1.21.2: the map extracted and drawn with
     * that pose. Into a GUI buffer source it becomes part of the picture; into the buffers of an old world renderer
     * ({@link RenderCapture}) it is submitted to the frame's collector, as the game's own map renderer does.
     */
    public static void renderMap(MapRenderer renderer, PoseStack pose, RenderBuffers buffers, int id, MapItemSavedData data, boolean active, int light) {
        MapRenderState state = new MapRenderState();
        renderer.extractRenderState(new MapId(id), data, state);
        if (buffers instanceof GuiBufferSource gui) gui.map(state, pose, active, light);
        else if (buffers instanceof RenderCapture capture) renderer.submit(state, pose, capture.collector(), active, light);
        else throw new UnsupportedOperationException("UniversalCraft: an old mod drew a map into buffers " + buffers.getClass().getName() + ", which are not a screen's or an old renderer's");
    }
}
