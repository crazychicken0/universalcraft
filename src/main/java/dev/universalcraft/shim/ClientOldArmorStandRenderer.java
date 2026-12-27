package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;

/**
 * ArmorStandRenderer as it was before 1.21.2, for mod classes that extended it (rule "extend" in client27.rules). The
 * game's renderer draws the stand from its state, which here also keeps the stand itself. Submitting calls the old
 * render(Entity, ...) with what the old dispatcher gave it (as {@link RenderOldEntity} does), so a mod's override runs;
 * the old LivingEntityRenderer.render it calls with super.render(...) is the game's drawing of the state, with the packed
 * light the mod passed on. The old questions are asked with the stand: the texture, through getTextureLocation(Entity)
 * and (ArmorStand), by default the game's skin, and whether the body is visible, through isBodyVisible(LivingEntity),
 * by default when the stand is not invisible, as before. Methods are declared under their intermediary names: those a
 * mod's methods have after translation.
 */
public class ClientOldArmorStandRenderer extends ArmorStandRenderer {
    /** The state being submitted and where to, for a super.render() during it; rendering happens on one thread. */
    private State submitting;
    private SubmitNodeCollector collector;
    private CameraRenderState camera;

    public ClientOldArmorStandRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    /** The state, with the stand it was extracted from, the partial tick and its yaw at that tick. */
    public static class State extends ArmorStandRenderState {
        public ArmorStand entity;
        public float partialTick;
        public float yaw;
    }

    /** render(entity, yaw, partialTick, poseStack, buffers, light) of EntityRenderer */
    public void method_3936(Entity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        method_4054((LivingEntity) entity, yaw, partialTick, poseStack, buffers, light);
    }

    /** render(entity, yaw, partialTick, poseStack, buffers, light) of LivingEntityRenderer: the game's drawing. */
    public void method_4054(LivingEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        State state = submitting;
        if (state == null || state.entity != entity) return;
        int was = state.lightCoords;
        state.lightCoords = light;
        try {
            super.submit(state, poseStack, collector, camera);
        } finally {
            state.lightCoords = was;
        }
    }

    /** getTextureLocation(entity) of EntityRenderer */
    public ResourceLocation method_3931(Entity entity) {
        return method_3880((ArmorStand) entity);
    }

    /** getTextureLocation(stand) */
    public ResourceLocation method_3880(ArmorStand stand) {
        return DEFAULT_SKIN_LOCATION;
    }

    /** isBodyVisible(entity) of LivingEntityRenderer */
    protected boolean method_4056(LivingEntity entity) {
        return !entity.isInvisible();
    }

    @Override
    public ResourceLocation getTextureLocation(ArmorStandRenderState state) {
        return state instanceof State s && s.entity != null ? method_3931(s.entity) : super.getTextureLocation(state);
    }

    @Override
    protected boolean isBodyVisible(ArmorStandRenderState state) {
        return state instanceof State s && s.entity != null ? method_4056(s.entity) : super.isBodyVisible(state);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ArmorStand stand, ArmorStandRenderState state, float partialTick) {
        super.extractRenderState(stand, state, partialTick);
        if (state instanceof State s) {
            s.entity = stand;
            s.partialTick = partialTick;
            s.yaw = Mth.lerp(partialTick, stand.yRotO, stand.getYRot());
        }
    }

    @Override
    public void submit(ArmorStandRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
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
