package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * The copy for 26.4: the old methods have the names a mod's methods have after translation to 26.4 (render shares its
 * id with submit, as for block entities), and MultiBufferSource is {@link RenderBuffers}. See the 1.21.10 copy.
 */
public abstract class RenderOldEntity<T extends Entity> extends EntityRenderer<T, RenderOldEntity.State> {
    private State submitting;
    private SubmitNodeCollector collector;
    private CameraRenderState camera;

    protected RenderOldEntity(EntityRendererProvider.Context context) {
        super(context);
    }

    public static class State extends EntityRenderState {
        public Entity entity;
        public float partialTick;
        public float yaw;
    }

    /** render(entity, yaw, partialTick, poseStack, buffers, light) */
    public void submit(Entity entity, float yaw, float partialTick, PoseStack poseStack, RenderBuffers buffers, int light) {
        if (submitting != null && submitting.entity == entity) super.submit(submitting, poseStack, collector, camera);
    }

    /** getTextureLocation(entity) */
    public abstract Identifier getTextureLocation(Entity entity);

    /** shouldShowName(entity) */
    @SuppressWarnings("unchecked")
    protected boolean shouldShowName(Entity entity) {
        return super.shouldShowName((T) entity, 0.0);
    }

    /** getRenderOffset(entity, partialTick) */
    public Vec3 getRenderOffset(Entity entity, float partialTick) {
        return Vec3.ZERO;
    }

    /** shouldRender(entity, frustum, x, y, z) for subclasses written before 1.21.2 (e.g. ContraptionEntityRenderer). */
    @SuppressWarnings("unchecked")
    public boolean shouldRender(Entity entity, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return super.shouldRender((T) entity, frustum, x, y, z, 0.0F);
    }

    @Override
    public boolean shouldRender(T entity, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z, float partialTick) {
        return shouldRender(entity, frustum, x, y, z);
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
        return shouldShowName(entity);
    }

    @Override
    public Vec3 getRenderOffset(State state) {
        return state.entity == null ? Vec3.ZERO : getRenderOffset(state.entity, state.partialTick);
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
            submit(state.entity, state.yaw, state.partialTick, poseStack, buffers, state.lightCoords);
        } finally {
            submitting = was;
            this.collector = wasCollector;
            this.camera = wasCamera;
        }
        buffers.submit();
    }
}
