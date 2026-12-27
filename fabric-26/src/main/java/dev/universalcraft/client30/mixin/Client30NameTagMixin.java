package dev.universalcraft.client30.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.universalcraft.shim.ClientRenderStates;
import dev.universalcraft.shim.RenderCapture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Posts Forge's RenderNameTagEvent for an entity being submitted, before the game submits its name tag, as Forge's
 * EntityRenderer.render posted it before drawing the name tag. The game decided whether to show the name when it made
 * the state (shouldShowName); the event's answer is applied to the state: DENY drops the name, ALLOW shows it where the
 * game would not (within the 64 blocks Forge kept to, at the entity's name tag attachment), and changed content
 * replaces the name. Without a change the game's own name stays, which is the entity's display name.
 */
@Mixin(EntityRenderer.class)
abstract class Client30NameTagMixin {
    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At("HEAD"))
    private void universalcraft$nameTagEvent(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci) {
        Entity entity = ClientRenderStates.entity(state);
        if (entity == null) return;
        float partialTick = ClientRenderStates.partialTick(state);
        Component display = entity.getDisplayName();
        RenderCapture buffers = new RenderCapture(collector);
        RenderNameTagEvent event = new RenderNameTagEvent(entity, display, (EntityRenderer<?, ?>) (Object) this, poseStack, buffers, state.lightCoords, partialTick);
        MinecraftForge.EVENT_BUS.post(event);
        buffers.submit();
        Event.Result result = event.getResult();
        if (result == Event.Result.DENY) {
            state.nameTag = null;
            return;
        }
        if (state.nameTag == null) {
            if (result != Event.Result.ALLOW || state.distanceToCameraSq > 4096.0) return;
            state.nameTagAttachment = entity.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, entity.getYRot(partialTick));
            state.nameTag = event.getContent();
        } else if (event.getContent() != display) {
            state.nameTag = event.getContent();
        }
    }
}