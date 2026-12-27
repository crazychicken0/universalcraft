package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.state.ItemFrameRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.phys.Vec3;

/**
 * ItemFrameRenderer as it was before 1.21.2, for mod classes that extended it (rule "extend" in client30.rules). The
 * game's renderer draws the frame from its state, which here also keeps the frame itself. Submitting calls the old
 * render(Entity, ...) with what the old dispatcher gave it (the yaw, the partial tick, the pose stack already moved by
 * the render offset, and the packed light), drawing into buffers that are handed to the collector afterwards
 * ({@link RenderCapture}); without an override, the old render(ItemFrame, ...) is the game's drawing of the state.
 *
 * <p>The old protected helpers a subclass calls: shouldShowName(frame), the game's answer at the frame's distance from
 * the camera; renderNameTag(frame, name, ...), the old EntityRenderer.renderNameTag, which skipped frames more than 64
 * blocks away and drew the name half a block above the frame's height, seen through blocks unless the frame is
 * discrete, 10 pixels higher for "deadmau5" (the game's name tag submission does the same drawing); getRenderOffset
 * (frame, partialTick), the game's offset for the frame's facing. The fields blockRenderer and itemRenderer are the
 * game's. Methods and fields are declared under their intermediary names.
 */
public class ClientOldItemFrameRenderer extends ItemFrameRenderer<ItemFrame> {
    /** blockRenderer */
    protected final BlockRenderDispatcher field_38891;
    /** itemRenderer */
    protected final ItemRenderer field_4720;

    private State submitting;
    private SubmitNodeCollector collector;
    private CameraRenderState camera;

    public ClientOldItemFrameRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.field_38891 = context.getBlockRenderDispatcher();
        this.field_4720 = Minecraft.getInstance().getItemRenderer();
    }

    /** The state, with the frame it was extracted from, the partial tick and its yaw at that tick. */
    public static class State extends ItemFrameRenderState {
        public ItemFrame entity;
        public float partialTick;
        public float yaw;
    }

    /** render(entity, yaw, partialTick, poseStack, buffers, light) of EntityRenderer */
    public void method_3936(Entity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        method_3994((ItemFrame) entity, yaw, partialTick, poseStack, buffers, light);
    }

    /** render(frame, yaw, partialTick, poseStack, buffers, light): the game's drawing of the frame being submitted. */
    public void method_3994(ItemFrame frame, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        State state = submitting;
        if (state == null || state.entity != frame) return;
        int was = state.lightCoords;
        state.lightCoords = light;
        try {
            super.submit(state, poseStack, collector, camera);
        } finally {
            state.lightCoords = was;
        }
    }

    /** shouldShowName(frame) */
    protected boolean method_23176(ItemFrame frame) {
        return super.shouldShowName(frame, entityRenderDispatcher.distanceToSqr(frame));
    }

    /** renderNameTag(frame, name, poseStack, buffers, light) */
    protected void method_23175(ItemFrame frame, Component name, PoseStack poseStack, MultiBufferSource buffers, int light) {
        double distanceSq = entityRenderDispatcher.distanceToSqr(frame);
        if (distanceSq > 4096.0 || collector == null) return;
        collector.submitNameTag(poseStack, new Vec3(0.0, frame.getBbHeight(), 0.0), "deadmau5".equals(name.getString()) ? -10 : 0,
                name, !frame.isDiscrete(), light, distanceSq, camera);
    }

    /** getRenderOffset(frame, partialTick) */
    public Vec3 method_23174(ItemFrame frame, float partialTick) {
        ItemFrameRenderState state = new ItemFrameRenderState();
        state.direction = frame.getDirection();
        return super.getRenderOffset(state);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ItemFrame frame, ItemFrameRenderState state, float partialTick) {
        super.extractRenderState(frame, state, partialTick);
        if (state instanceof State s) {
            s.entity = frame;
            s.partialTick = partialTick;
            s.yaw = Mth.lerp(partialTick, frame.yRotO, frame.getYRot());
        }
    }

    @Override
    public void submit(ItemFrameRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!(state instanceof State s) || s.entity == null) {
            super.submit(state, poseStack, collector, camera);
            return;
        }
        RenderCapture buffers = new RenderCapture(collector);
        State was = submitting;
        SubmitNodeCollector wasCollector = this.collector;
        CameraRenderState wasCamera = this.camera;
        submitting = s;
        this.collector = collector;
        this.camera = camera;
        try {
            method_3936(s.entity, s.yaw, s.partialTick, poseStack, buffers, s.lightCoords);
        } finally {
            submitting = was;
            this.collector = wasCollector;
            this.camera = wasCamera;
        }
        buffers.submit();
    }
}
