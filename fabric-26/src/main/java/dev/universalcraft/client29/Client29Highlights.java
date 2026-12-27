package dev.universalcraft.client29;

import dev.universalcraft.shim.Client29CaptureSource;
import dev.universalcraft.shim.Client29Level;
import dev.universalcraft.shim.RenderCapture;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.client.event.RenderHighlightEvent;
import net.minecraftforge.common.MinecraftForge;

/**
 * The copy for 26.4: Forge's RenderHighlightEvent.Block from Fabric API's BEFORE_BLOCK_OUTLINE, with the pose stack the
 * game submits the outline with and buffers that record what listeners draw (RenderCapture over the frame's collector).
 * During the event RenderBuffers.bufferSource() of the level renderer answers the same buffers (Client29Level); what
 * was written and not yet handed over by ending a batch is handed to the collector after the event. See the 1.21.10
 * copy for what is posted when.
 */
public final class Client29Highlights {
    private Client29Highlights() {}

    static void register() {
        LevelRenderEvents.BEFORE_BLOCK_OUTLINE.register(Client29Highlights::beforeOutline);
    }

    private static boolean beforeOutline(LevelSubmitContext context, BlockOutlineRenderState outline) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!(minecraft.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return true;
        RenderCapture capture = new RenderCapture(context.submitNodeCollector());
        Client29CaptureSource buffers = new Client29CaptureSource(capture);
        Client29CaptureSource was = Client29Level.drawing(buffers);
        boolean cancelled;
        try {
            cancelled = MinecraftForge.EVENT_BUS.post(new RenderHighlightEvent.Block(context.levelRenderer(), minecraft.gameRenderer.mainCamera(),
                    hit, context.levelState().worldPartialTicks, context.poseStack(), buffers));
        } finally {
            Client29Level.drawing(was);
        }
        capture.submit();
        return !cancelled;
    }
}
