package net.minecraftforge.client.event;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import dev.universalcraft.shim.RenderBuffers;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

/**
 * Forge's event before the outline of what the player looks at is drawn, on MinecraftForge.EVENT_BUS. Only the block
 * form is posted, by Client29Highlights from Fabric API's BEFORE_BLOCK_OUTLINE, which comes where the game draws the
 * outline of the block looked at; cancelling it leaves the game's outline out, as with Forge. Forge's Entity form has
 * no counterpart here (the game draws no entity outline), so it is not defined and mods using it stay reported.
 *
 * <p>The pose stack is the one the game draws the outline with. Forge's had the camera's rotation in it, since 1.21.2
 * the game keeps that in the model-view matrix instead; both are camera-relative, so what is drawn at (position minus
 * camera) lands where it did. The copy for 26.4: the buffers (RenderBuffers, the stand-in for MultiBufferSource) record what is drawn into them and hand it to the frame's collector after the event (RenderCapture); RenderBuffers.bufferSource() answers the same ones during it.
 */
@Cancelable
public abstract class RenderHighlightEvent extends Event {
    private final LevelRenderer levelRenderer;
    private final Camera camera;
    private final HitResult target;
    private final float partialTick;
    private final PoseStack poseStack;
    private final RenderBuffers multiBufferSource;

    protected RenderHighlightEvent(LevelRenderer levelRenderer, Camera camera, HitResult target, float partialTick, PoseStack poseStack,
            RenderBuffers multiBufferSource) {
        this.levelRenderer = levelRenderer;
        this.camera = camera;
        this.target = target;
        this.partialTick = partialTick;
        this.poseStack = poseStack;
        this.multiBufferSource = multiBufferSource;
    }

    public LevelRenderer getLevelRenderer() {
        return levelRenderer;
    }

    public Camera getCamera() {
        return camera;
    }

    public HitResult getTarget() {
        return target;
    }

    public float getPartialTick() {
        return partialTick;
    }

    public PoseStack getPoseStack() {
        return poseStack;
    }

    public RenderBuffers getMultiBufferSource() {
        return multiBufferSource;
    }

    /** Before the outline of the block looked at. */
    @Cancelable
    public static class Block extends RenderHighlightEvent {
        public Block(LevelRenderer levelRenderer, Camera camera, BlockHitResult target, float partialTick, PoseStack poseStack,
                RenderBuffers multiBufferSource) {
            super(levelRenderer, camera, target, partialTick, poseStack, multiBufferSource);
        }

        @Override
        public BlockHitResult getTarget() {
            return (BlockHitResult) super.getTarget();
        }
    }
}
