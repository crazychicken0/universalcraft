package dev.universalcraft.client29;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.BlockOutlineRenderState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.client.event.RenderHighlightEvent;
import net.minecraftforge.common.MinecraftForge;

/**
 * Forge's RenderHighlightEvent.Block, posted from Fabric API's BEFORE_BLOCK_OUTLINE: once a frame, where the game
 * draws the outline of the block looked at, with the level renderer, the camera, the block hit, the partial tick the
 * level is drawn with, the pose stack and buffers the game draws the outline with. Cancelling it leaves the game's
 * outline out, as with Forge.
 *
 * <p>Forge posted it whenever the hit was a block; the game (and so Fabric API) skips the outline of air and of blocks
 * outside the world border, so the event is not posted for those two either.
 */
public final class Client29Highlights {
    private Client29Highlights() {}

    static void register() {
        WorldRenderEvents.BEFORE_BLOCK_OUTLINE.register(Client29Highlights::beforeOutline);
    }

    private static boolean beforeOutline(WorldRenderContext context, BlockOutlineRenderState outline) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!(minecraft.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return true;
        float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        return !MinecraftForge.EVENT_BUS.post(new RenderHighlightEvent.Block(context.worldRenderer(), minecraft.gameRenderer.getMainCamera(),
                hit, partialTick, context.matrices(), context.consumers()));
    }
}
