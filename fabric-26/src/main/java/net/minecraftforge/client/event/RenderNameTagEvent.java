package net.minecraftforge.client.event;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.eventbus.api.Event;

/**
 * The copy for 26.4, where MultiBufferSource is RenderBuffers. Forge's RenderNameTagEvent on MinecraftForge.EVENT_BUS (area client30): whether and with what text an entity's name
 * tag is drawn. ALLOW draws it even where the game would not, DENY never, DEFAULT as the game decides; the content
 * replaces the name. Posted by Client30NameTagMixin each time the game submits an entity made from an entity
 * (EntityRenderer.submit, which every renderer reaches through its super calls as every old renderer reached
 * EntityRenderer.render), with the frame's pose stack, buffers recording what listeners draw (RenderCapture), the packed
 * light and the partial tick; and by old renderers that post it themselves.
 */
@Event.HasResult
public class RenderNameTagEvent extends EntityEvent {
    private Component nameplateContent;
    private final Component originalContent;
    private final EntityRenderer<?, ?> entityRenderer;
    private final PoseStack poseStack;
    private final dev.universalcraft.shim.RenderBuffers multiBufferSource;
    private final int packedLight;
    private final float partialTick;

    public RenderNameTagEvent(Entity entity, Component content, EntityRenderer<?, ?> entityRenderer, PoseStack poseStack,
            dev.universalcraft.shim.RenderBuffers multiBufferSource, int packedLight, float partialTick) {
        super(entity);
        this.originalContent = content;
        this.nameplateContent = content;
        this.entityRenderer = entityRenderer;
        this.poseStack = poseStack;
        this.multiBufferSource = multiBufferSource;
        this.packedLight = packedLight;
        this.partialTick = partialTick;
    }

    public void setContent(Component contents) {
        this.nameplateContent = contents;
    }

    public Component getContent() {
        return nameplateContent;
    }

    public Component getOriginalContent() {
        return originalContent;
    }

    public EntityRenderer<?, ?> getEntityRenderer() {
        return entityRenderer;
    }

    public PoseStack getPoseStack() {
        return poseStack;
    }

    public dev.universalcraft.shim.RenderBuffers getMultiBufferSource() {
        return multiBufferSource;
    }

    public int getPackedLight() {
        return packedLight;
    }

    public float getPartialTick() {
        return partialTick;
    }
}
