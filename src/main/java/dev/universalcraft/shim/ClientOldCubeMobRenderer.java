package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.SlimeRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Slime;

/**
 * MobRenderer as it was before 1.21.2, for mod classes that extended it with the game's slime or magma cube model
 * (rule "extend ... if=" in client28.rules: only for those models, because the game's models draw from a render state
 * of their own type, here the slime's). The state is extracted as the game's slime renderers extract it (the squish
 * between the last two ticks and the size), so the model animates as the old one did from the entity; it also keeps the
 * entity, the partial tick and the yaw.
 *
 * <p>The old questions are asked with the entity: the texture through getTextureLocation(Entity), which every old
 * renderer had to answer; the extra scaling through scale(LivingEntity, PoseStack, partialTick), by default none, as
 * before; and whether to show the name through shouldShowName(Entity), (LivingEntity) and (Mob), the last of which is
 * the game's answer at the distance the game asked about. Submitting calls the old render(Entity, ...) with what the old
 * dispatcher gave it (as {@link RenderOldEntity} does), so a mod's override runs; the old LivingEntityRenderer and
 * MobRenderer render it reaches through super.render(...) are the game's drawing of the state, with the packed light
 * the mod passed on. Layers are added as before; old ones are {@link ClientOldRenderLayer}. Methods are declared under
 * their intermediary names: those a mod's methods have after translation.
 */
public abstract class ClientOldCubeMobRenderer extends MobRenderer<Slime, ClientOldCubeMobRenderer.State, EntityModel<SlimeRenderState>> {
    /** The state being submitted and where to, for a super.render() during it; rendering happens on one thread. */
    private State submitting;
    private SubmitNodeCollector collector;
    private CameraRenderState camera;
    /** The squared distance the game asked shouldShowName about; extraction happens on one thread. */
    private double distanceSq;

    protected ClientOldCubeMobRenderer(EntityRendererProvider.Context context, EntityModel<SlimeRenderState> model, float shadowRadius) {
        super(context, model, shadowRadius);
    }

    /** The slime's state, with the entity it was extracted from, the partial tick and its yaw at that tick. */
    public static class State extends SlimeRenderState {
        public Slime entity;
        public float partialTick;
        public float yaw;
    }

    /** render(entity, yaw, partialTick, poseStack, buffers, light) of EntityRenderer */
    public void method_3936(Entity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        method_4072((Mob) entity, yaw, partialTick, poseStack, buffers, light);
    }

    /** render(mob, yaw, partialTick, poseStack, buffers, light) of MobRenderer (it drew the leash, which the game now draws) */
    public void method_4072(Mob mob, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        method_4054(mob, yaw, partialTick, poseStack, buffers, light);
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

    /** getTextureLocation(entity), which every old renderer had to answer. */
    public abstract ResourceLocation method_3931(Entity entity);

    /** scale(entity, poseStack, partialTick) of LivingEntityRenderer: none by default. */
    protected void method_4042(LivingEntity entity, PoseStack poseStack, float partialTick) {
    }

    /** shouldShowName(entity) of EntityRenderer */
    protected boolean method_3921(Entity entity) {
        return method_4055((LivingEntity) entity);
    }

    /** shouldShowName(entity) of LivingEntityRenderer */
    protected boolean method_4055(LivingEntity entity) {
        return method_4071((Mob) entity);
    }

    /** shouldShowName(mob) of MobRenderer: the game's answer. */
    protected boolean method_4071(Mob mob) {
        return super.shouldShowName((Slime) mob, distanceSq);
    }

    @Override
    public ResourceLocation getTextureLocation(State state) {
        return method_3931(state.entity);
    }

    @Override
    protected void scale(State state, PoseStack poseStack) {
        if (state.entity != null) method_4042(state.entity, poseStack, state.partialTick);
    }

    @Override
    protected boolean shouldShowName(Slime slime, double distanceSq) {
        this.distanceSq = distanceSq;
        return method_3921(slime);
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
            method_3936(state.entity, state.yaw, state.partialTick, poseStack, buffers, state.lightCoords);
        } finally {
            submitting = was;
            this.collector = wasCollector;
            this.camera = wasCamera;
        }
        buffers.submit();
    }
}
