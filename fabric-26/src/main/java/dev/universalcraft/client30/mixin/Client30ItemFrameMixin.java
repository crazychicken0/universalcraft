package dev.universalcraft.client30.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.universalcraft.shim.ClientRenderStates;
import dev.universalcraft.shim.RenderCapture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.minecraft.client.renderer.entity.state.ItemFrameRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraftforge.client.event.RenderItemInFrameEvent;
import net.minecraftforge.common.MinecraftForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Posts Forge's RenderItemInFrameEvent where Forge's ItemFrameRenderer did: once the pose is turned by the frame's
 * rotation, before the map (first injection) or the item (second) is drawn. The game turns the pose separately in each
 * of the two branches, as the third and fifth turn of the method; Forge turned it once just before posting. Cancelling
 * skips the drawing: the pose pushed at the start of the method is popped and the method left, which is all that
 * remained after the drawing. What listeners write into the buffers is handed to the frame's collector.
 */
@Mixin(ItemFrameRenderer.class)
abstract class Client30ItemFrameMixin {
    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemFrameRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = {
                @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;rotateDegrees(Lcom/mojang/math/Axis;F)V", ordinal = 2, shift = At.Shift.AFTER),
                @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;rotateDegrees(Lcom/mojang/math/Axis;F)V", ordinal = 4, shift = At.Shift.AFTER)
            }, cancellable = true, require = 2)
    private void universalcraft$itemInFrame(ItemFrameRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci) {
        if (!(ClientRenderStates.entity(state) instanceof ItemFrame frame)) return;
        RenderCapture buffers = new RenderCapture(collector);
        boolean cancelled = MinecraftForge.EVENT_BUS.post(new RenderItemInFrameEvent(frame, (ItemFrameRenderer<?>) (Object) this, poseStack, buffers, state.lightCoords));
        buffers.submit();
        if (cancelled) {
            poseStack.popPose();
            ci.cancel();
        }
    }
}