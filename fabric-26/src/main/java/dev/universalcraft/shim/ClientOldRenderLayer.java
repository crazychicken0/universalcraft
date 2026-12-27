package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The copy for 26.4: the old methods have the names a mod's methods have after translation to 26.4 (render shares its
 * id with submit), and MultiBufferSource is {@link RenderBuffers}. See the 1.21.10 copy.
 */
public abstract class ClientOldRenderLayer extends RenderLayer<EntityRenderState, EntityModel<EntityRenderState>> {
    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft");
    private static final java.util.Set<Class<?>> WARNED = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private final RenderLayerParent<EntityRenderState, EntityModel<EntityRenderState>> parent;
    private EntityRenderState submitting;

    protected ClientOldRenderLayer(RenderLayerParent<EntityRenderState, EntityModel<EntityRenderState>> parent) {
        super(parent);
        this.parent = parent;
    }

    /** render(poseStack, buffers, light, entity, limbSwing, limbSwingAmount, partialTick, ageInTicks, netHeadYaw, headPitch) */
    public abstract void submit(PoseStack poseStack, RenderBuffers buffers, int light, Entity entity, float limbSwing,
            float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch);

    /** getTextureLocation(entity) */
    @SuppressWarnings({"unchecked", "rawtypes"})
    protected Identifier getTextureLocation(Entity entity) {
        EntityRenderState state = submitting;
        if (state instanceof LivingEntityRenderState living && ClientRenderStates.entity(state) == entity
                && parent instanceof LivingEntityRenderer renderer) {
            return renderer.getTextureLocation(living);
        }
        throw new IllegalStateException("getTextureLocation of an old render layer outside of drawing its entity");
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, EntityRenderState state, float yRot, float xRot) {
        Entity entity = ClientRenderStates.entity(state);
        if (entity == null || !(state instanceof LivingEntityRenderState living)) {
            if (WARNED.add(getClass())) LOG.warn("{} is a render layer made before 1.21.2 and cannot draw a {} that was not made from an entity", getClass().getName(), state.getClass().getSimpleName());
            return;
        }
        RenderCapture buffers = new RenderCapture(collector);
        EntityRenderState was = submitting;
        submitting = state;
        boolean guarded = S33Guard.converted(this);
        try {
            submit(guarded ? S33Guard.copy(poseStack) : poseStack, buffers, light, entity, living.walkAnimationPos, living.walkAnimationSpeed,
                    ClientRenderStates.partialTick(state), living.ageInTicks, yRot, xRot);
        } catch (Throwable problem) {
            if (!guarded) throw problem;
            S33Guard.failed("render layer", this, problem);
            return;
        } finally {
            submitting = was;
        }
        buffers.submit();
    }
}
