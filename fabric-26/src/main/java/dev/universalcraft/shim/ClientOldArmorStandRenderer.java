package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;

/** The copy for 26.4, with the names a mod's methods have after translation to 26.4 (render shares its id with submit). See the 1.21.10 copy. */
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
    public void submit(Entity entity, float yaw, float partialTick, PoseStack poseStack, RenderBuffers buffers, int light) {
        submit((LivingEntity) entity, yaw, partialTick, poseStack, buffers, light);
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

    /** getTextureLocation(entity) of EntityRenderer */
    public Identifier getTextureLocation(Entity entity) {
        return getTextureLocation((ArmorStand) entity);
    }

    /** getTextureLocation(stand) */
    public Identifier getTextureLocation(ArmorStand stand) {
        return DEFAULT_SKIN_LOCATION;
    }

    /** isBodyVisible(entity) of LivingEntityRenderer */
    protected boolean isBodyVisible(LivingEntity entity) {
        return !entity.isInvisible();
    }

    @Override
    public Identifier getTextureLocation(ArmorStandRenderState state) {
        return state instanceof State s && s.entity != null ? getTextureLocation((Entity) s.entity) : super.getTextureLocation(state);
    }

    @Override
    protected boolean isBodyVisible(ArmorStandRenderState state) {
        return state instanceof State s && s.entity != null ? isBodyVisible(s.entity) : super.isBodyVisible(state);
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
            submit((Entity) s.entity, s.yaw, s.partialTick, poseStack, buffers, s.lightCoords);
        } finally {
            submitting = was;
            this.collector = wasCollector;
            this.camera = wasCamera;
        }
        buffers.submit();
    }
}
