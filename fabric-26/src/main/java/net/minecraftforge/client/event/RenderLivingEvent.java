package net.minecraftforge.client.event;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import dev.universalcraft.shim.RenderBuffers;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

/**
 * Forge's events around drawing a living entity, on MinecraftForge.EVENT_BUS. Posted by Client28LivingRenderMixin where
 * Forge posted them: Pre at the start of LivingEntityRenderer's drawing of an entity (cancelling it skips the drawing,
 * name tag included), Post at its end, with the entity, the renderer, the partial tick, the pose stack the game draws
 * with, buffers and the packed light. Since 1.21.9 the game submits what it draws and draws it later in the frame:
 * the buffers record what a listener writes into them and hand it to the frame after Post (RenderCapture), and the
 * game's own models are drawn after both events. Only states the game made from an entity are drawn with the events
 * (see ClientRenderStates); the game makes all of its own that way. The copy for 26.4, where MultiBufferSource is the
 * stand-in RenderBuffers.
 */
public abstract class RenderLivingEvent<T extends LivingEntity, M extends EntityModel<?>> extends Event {
    private final LivingEntity entity;
    private final LivingEntityRenderer<?, ?, ?> renderer;
    private final float partialTick;
    private final PoseStack poseStack;
    private final RenderBuffers multiBufferSource;
    private final int packedLight;

    protected RenderLivingEvent(LivingEntity entity, LivingEntityRenderer<?, ?, ?> renderer, float partialTick, PoseStack poseStack,
            RenderBuffers multiBufferSource, int packedLight) {
        this.entity = entity;
        this.renderer = renderer;
        this.partialTick = partialTick;
        this.poseStack = poseStack;
        this.multiBufferSource = multiBufferSource;
        this.packedLight = packedLight;
    }

    public LivingEntity getEntity() {
        return entity;
    }

    public LivingEntityRenderer<?, ?, ?> getRenderer() {
        return renderer;
    }

    public float getPartialTick() {
        return partialTick;
    }

    public PoseStack getPoseStack() {
        return poseStack;
    }

    public RenderBuffers getMultiBufferSource() {
        return multiBufferSource;
    }

    public int getPackedLight() {
        return packedLight;
    }

    @Cancelable
    public static class Pre<T extends LivingEntity, M extends EntityModel<?>> extends RenderLivingEvent<T, M> {
        public Pre(LivingEntity entity, LivingEntityRenderer<?, ?, ?> renderer, float partialTick, PoseStack poseStack,
                RenderBuffers multiBufferSource, int packedLight) {
            super(entity, renderer, partialTick, poseStack, multiBufferSource, packedLight);
        }
    }

    public static class Post<T extends LivingEntity, M extends EntityModel<?>> extends RenderLivingEvent<T, M> {
        public Post(LivingEntity entity, LivingEntityRenderer<?, ?, ?> renderer, float partialTick, PoseStack poseStack,
                RenderBuffers multiBufferSource, int packedLight) {
            super(entity, renderer, partialTick, poseStack, multiBufferSource, packedLight);
        }
    }
}
