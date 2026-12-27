package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MapRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.MapRenderState;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

/**
 * Rules of client31.rules (1.21.10): old drawing calls of item frame renderers written before 1.21.2 (Tinkers'
 * FancyItemFrameRenderer), which draw into the buffers UniversalCraft gives old renderers ({@link RenderCapture}).
 * Since 1.21.9 maps and items are submitted to the frame's collector; into a RenderCapture they are submitted to its
 * collector, which is what the game's own item frame renderer does. 26.4 has its own rules (gui4-26.rules,
 * ClientItemRenderer), which win there.
 */
public final class Client31Frames {
    private Client31Frames() {}

    /** GameRenderer.getMapRenderer(): since 1.21.2 the one map renderer is kept by Minecraft. */
    public static MapRenderer mapRenderer(GameRenderer gameRenderer) {
        return Minecraft.getInstance().getMapRenderer();
    }

    /**
     * MapRenderer.render(pose, buffers, mapId, data, active, light) of before 1.21.2: the map is extracted into a state
     * and submitted with that pose. Only buffers of an old renderer have a collector to submit to; anything else throws.
     */
    public static void renderMap(MapRenderer renderer, PoseStack pose, MultiBufferSource buffers, int id, MapItemSavedData data, boolean active, int light) {
        if (!(buffers instanceof RenderCapture capture)) {
            throw new UnsupportedOperationException("UniversalCraft: an old mod drew a map into buffers " + buffers.getClass().getName() + ", which are not an old renderer's");
        }
        MapRenderState state = new MapRenderState();
        renderer.extractRenderState(new MapId(id), data, state);
        renderer.render(state, pose, capture.collector(), active, light);
    }

    /**
     * ItemRenderer.renderStatic(stack, context, light, overlay, pose, buffers, level, seed) of before 1.21.4, without an
     * entity: the stack is resolved as the game resolves a top-level item (updateForTopItem, no owner) and submitted with
     * that light and overlay. Only buffers of an old renderer have a collector to submit to; anything else throws.
     */
    public static void renderStatic(ItemRenderer renderer, ItemStack stack, ItemDisplayContext context, int light, int overlay, PoseStack pose,
                                    MultiBufferSource buffers, Level level, int seed) {
        if (stack.isEmpty()) return;
        if (!(buffers instanceof RenderCapture capture)) {
            throw new UnsupportedOperationException("UniversalCraft: an old mod drew an item into buffers " + buffers.getClass().getName() + ", which are not an old renderer's");
        }
        ItemStackRenderState state = new ItemStackRenderState();
        Minecraft.getInstance().getItemModelResolver().updateForTopItem(state, stack, context, level, null, seed);
        state.submit(pose, capture.collector(), light, overlay, 0);
    }
}
