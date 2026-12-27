package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * EntityRenderer as it was before 1.21.2, for mod classes that extended it directly (rule "extend" in render.rules).
 * Since 1.21.2 the game first extracts a render state from the entity and later submits the state. Here the state keeps
 * the entity itself, and submitting calls the old render method with what the old dispatcher gave it: the entity's
 * yaw and the partial tick, the pose stack moved to the entity and by its render offset (the game moves it the same way
 * before submit), and the packed light, which the state was extracted with exactly as the old dispatcher computed it.
 * What it draws is recorded by {@link RenderCapture} and handed to the collector.
 *
 * <p>The old EntityRenderer.render drew the name tag, so a mod's {@code super.render(...)} submits the state's name tag
 * here (and the leash, which the game now draws for every renderer). The game decides whether there is a name tag from
 * shouldShowName, which asks the old method, so a mod's override of it still counts. The old getRenderOffset is asked
 * likewise. Methods are declared under their intermediary names: those a mod's methods have after translation.
 */
public abstract class RenderOldEntity<T extends Entity> extends EntityRenderer<T, RenderOldEntity.State> {
    /** The state being submitted and where to, for a super.render() during it; rendering happens on one thread. */
    private State submitting;
    private SubmitNodeCollector collector;
    private CameraRenderState camera;

    protected RenderOldEntity(EntityRendererProvider.Context context) {
        super(context);
    }

    /** The state: the entity, the partial tick, and its yaw at that tick. */
    public static class State extends EntityRenderState {
        public Entity entity;
        public float partialTick;
        public float yaw;
    }

    /** render(entity, yaw, partialTick, poseStack, buffers, light): what the old renderer itself did, the name tag. */
    public void method_3936(Entity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        if (submitting != null && submitting.entity == entity) super.submit(submitting, poseStack, collector, camera);
    }

    /** getTextureLocation(entity), which every old renderer had to answer. */
    public abstract ResourceLocation method_3931(Entity entity);

    /** shouldShowName(entity): the old default, which the game's own still is (it ignores the distance it is given). */
    @SuppressWarnings("unchecked")
    protected boolean method_3921(Entity entity) {
        return super.shouldShowName((T) entity, 0.0);
    }

    /** getRenderOffset(entity, partialTick): none by default. */
    public Vec3 method_23169(Entity entity, float partialTick) {
        return Vec3.ZERO;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(T entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.entity = entity;
        state.partialTick = partialTick;
        state.yaw = Mth.lerp(partialTick, entity.yRotO, entity.getYRot());
    }

    @Override
    protected boolean shouldShowName(T entity, double distanceSq) {
        return method_3921(entity);
    }

    @Override
    public Vec3 getRenderOffset(State state) {
        return state.entity == null ? Vec3.ZERO : method_23169(state.entity, state.partialTick);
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
