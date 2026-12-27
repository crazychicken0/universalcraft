package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * RenderLayer as it was before 1.21.2, for mod classes that extended it (rule "extend" in client28.rules). The old
 * layer was handed the entity and drew into the frame's buffers at once; the game now hands it the entity's render
 * state and a collector. Submitting calls the old render(poseStack, buffers, light, entity, limbSwing, limbSwingAmount,
 * partialTick, ageInTicks, netHeadYaw, headPitch) with the entity the state was made from ({@link ClientRenderStates})
 * and the values the old LivingEntityRenderer passed, which the game has since computed the same way into the state:
 * walkAnimationPos and walkAnimationSpeed (zero while riding or dead, the position tripled for babies, the speed at most
 * 1), the partial tick, ageInTicks (tickCount plus the partial tick), and the head yaw and pitch relative to the body
 * that the game hands to submit. The pose stack is the one the game hands to layers, set up as the old renderer set it
 * up before calling its layers. What the old method draws is recorded by {@link RenderCapture} and handed to the
 * collector.
 *
 * <p>A state that was not made from an entity (none of the game's are) cannot be drawn by the old method; that is
 * logged once per layer class. getTextureLocation(entity) asks the parent renderer for the texture of the state being
 * submitted, which was made from that entity. Methods are declared under their intermediary names.
 */
public abstract class ClientOldRenderLayer extends RenderLayer<EntityRenderState, EntityModel<EntityRenderState>> {
    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft");
    private static final java.util.Set<Class<?>> WARNED = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private final RenderLayerParent<EntityRenderState, EntityModel<EntityRenderState>> parent;
    /** The state being submitted, for getTextureLocation during it; rendering happens on one thread. */
    private EntityRenderState submitting;

    protected ClientOldRenderLayer(RenderLayerParent<EntityRenderState, EntityModel<EntityRenderState>> parent) {
        super(parent);
        this.parent = parent;
    }

    /** render(poseStack, buffers, light, entity, limbSwing, limbSwingAmount, partialTick, ageInTicks, netHeadYaw, headPitch) */
    public abstract void method_4199(PoseStack poseStack, MultiBufferSource buffers, int light, Entity entity, float limbSwing,
            float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch);

    /** getTextureLocation(entity): the parent's texture for the state being drawn, which was made from the entity. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    protected ResourceLocation method_23194(Entity entity) {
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
        try {
            method_4199(poseStack, buffers, light, entity, living.walkAnimationPos, living.walkAnimationSpeed,
                    ClientRenderStates.partialTick(state), living.ageInTicks, yRot, xRot);
        } finally {
            submitting = was;
        }
        buffers.submit();
    }
}
