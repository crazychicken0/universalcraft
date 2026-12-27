package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.SlimeRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.cubemob.Slime;

/**
 * The copy for 26.4, with the names a mod's methods have after translation to 26.4 (render shares its id with submit;
 * MobRenderer's own old render, whose id the game no longer has, keeps its old name). See the 1.21.10 copy. The state
 * is extracted as AbstractCubeMobRenderer extracts it.
 */
public abstract class ClientOldCubeMobRenderer extends MobRenderer<Slime, ClientOldCubeMobRenderer.State, EntityModel<SlimeRenderState>> {
    private State submitting;
    private SubmitNodeCollector collector;
    private CameraRenderState camera;
    private double distanceSq;

    protected ClientOldCubeMobRenderer(EntityRendererProvider.Context context, EntityModel<SlimeRenderState> model, float shadowRadius) {
        super(context, model, shadowRadius);
    }

    public static class State extends SlimeRenderState {
        public Slime entity;
        public float partialTick;
        public float yaw;
    }

    /** render(entity, yaw, partialTick, poseStack, buffers, light) of EntityRenderer */
    public void submit(Entity entity, float yaw, float partialTick, PoseStack poseStack, RenderBuffers buffers, int light) {
        render((Mob) entity, yaw, partialTick, poseStack, buffers, light);
    }

    /** render(mob, yaw, partialTick, poseStack, buffers, light) of MobRenderer */
    public void render(Mob mob, float yaw, float partialTick, PoseStack poseStack, RenderBuffers buffers, int light) {
        submit((LivingEntity) mob, yaw, partialTick, poseStack, buffers, light);
    }

    /** render(entity, yaw, partialTick, poseStack, buffers, light) of LivingEntityRenderer: the game's drawing. */
    public void submit(LivingEntity entity, float yaw, float partialTick, PoseStack poseStack, RenderBuffers buffers, int light) {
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

    /** getTextureLocation(entity) */
    public abstract Identifier getTextureLocation(Entity entity);

    /** scale(entity, poseStack, partialTick) of LivingEntityRenderer */
    protected void scale(LivingEntity entity, PoseStack poseStack, float partialTick) {
    }

    /** shouldShowName(entity) of EntityRenderer */
    protected boolean shouldShowName(Entity entity) {
        return shouldShowName((LivingEntity) entity);
    }

    /** shouldShowName(entity) of LivingEntityRenderer */
    protected boolean shouldShowName(LivingEntity entity) {
        return shouldShowName((Mob) entity);
    }

    /** shouldShowName(mob) of MobRenderer: the game's answer. */
    protected boolean shouldShowName(Mob mob) {
        return super.shouldShowName((Slime) mob, distanceSq);
    }

    @Override
    public Identifier getTextureLocation(State state) {
        return getTextureLocation((Entity) state.entity);
    }

    @Override
    protected void scale(State state, PoseStack poseStack) {
        if (state.entity != null) scale((LivingEntity) state.entity, poseStack, state.partialTick);
    }

    @Override
    protected boolean shouldShowName(Slime slime, double distanceSq) {
        this.distanceSq = distanceSq;
        return shouldShowName((Entity) slime);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(Slime slime, State state, float partialTick) {
        super.extractRenderState(slime, state, partialTick);
        state.squish = Mth.lerp(partialTick, slime.oSquish, slime.squish);
        state.size = slime.getSize();
        state.entity = slime;
        state.partialTick = partialTick;
        state.yaw = Mth.lerp(partialTick, slime.yRotO, slime.getYRot());
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.entity == null) return;
        RenderCapture buffers = new RenderCapture(collector);
        State was = submitting;
        SubmitNodeCollector wasCollector = this.collector;
        CameraRenderState wasCamera = this.camera;
        submitting = state;
        this.collector = collector;
        this.camera = camera;
        try {
            submit((Entity) state.entity, state.yaw, state.partialTick, poseStack, buffers, state.lightCoords);
        } finally {
            submitting = was;
            this.collector = wasCollector;
            this.camera = wasCamera;
        }
        buffers.submit();
    }
}
