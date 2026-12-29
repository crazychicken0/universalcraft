package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The copy for 26.4. Mods' old methods arrive here as render became submit in 1.21.9 (same id) and MultiBufferSource
 * is {@link RenderBuffers}.
 *
 * <p>BlockEntityRenderer as it was from 1.21.5 to 1.21.8, when render was also given the camera position, for mod classes that implemented it directly (rule "implement" in
 * render.rules). Since 1.21.9 the game first extracts a render state from the block entity and later submits it. Here
 * the state keeps the block entity itself, and submitting calls the old render method with what the old dispatcher
 * gave it: the partial tick, the pose stack moved to the block (the game moves it the same way before submit), the
 * packed light the state was extracted with and no overlay. What it draws is recorded by {@link RenderCapture} and
 * handed to the collector.
 *
 * <p>The old renderer could decide per block entity whether to draw outside the view; the game now asks the renderer
 * alone. This answers yes, so the game never culls these by the view, and draws whatever the old one drew and more,
 * which only costs time.
 */
public interface RenderOldBlockEntity5<T extends BlockEntity> extends BlockEntityRenderer<T, RenderOldBlockEntity5.State> {
    /** render(BlockEntity, float, PoseStack, MultiBufferSource, int, int, Vec3) */
    void submit(BlockEntity blockEntity, float partialTick, PoseStack poseStack, RenderBuffers buffers, int light, int overlay, Vec3 cameraPos);

    /** shouldRenderOffScreen(BlockEntity), as 1.21.5 to 1.21.7 had it, which the game no longer calls; see above. */
    default boolean shouldRenderOffScreen(BlockEntity blockEntity) {
        return false;
    }

    /** NeoForge's getRenderBoundingBox(BlockEntity), which the game no longer has. */
    default net.minecraft.world.phys.AABB getRenderBoundingBox(BlockEntity blockEntity) {
        return new net.minecraft.world.phys.AABB(blockEntity.getBlockPos());
    }

    /** The state: the block entity and how far the frame is between ticks. */
    class State extends BlockEntityRenderState {
        public BlockEntity blockEntity;
        public float partialTick;
        public Vec3 cameraPos;
    }

    @Override
    default State createRenderState() {
        return new State();
    }

    @Override
    default void extractRenderState(T blockEntity, State state, float partialTick, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTick, cameraPos, crumbling);
        state.blockEntity = blockEntity;
        state.partialTick = partialTick;
        state.cameraPos = cameraPos;
    }

    @Override
    default void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.blockEntity == null) return;
        RenderCapture buffers = new RenderCapture(collector);
        submit(state.blockEntity, state.partialTick, poseStack, buffers, state.lightCoords, OverlayTexture.NO_OVERLAY, state.cameraPos);
        buffers.submit();
    }

    @Override
    default boolean shouldRenderOffScreen() {
        return true;
    }
}


