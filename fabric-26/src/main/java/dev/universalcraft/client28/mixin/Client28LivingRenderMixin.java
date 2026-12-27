package dev.universalcraft.client28.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.universalcraft.shim.ClientRenderStates;
import dev.universalcraft.shim.RenderCapture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.common.MinecraftForge;

import java.util.ArrayDeque;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Forge's RenderLivingEvent.Pre and Post around LivingEntityRenderer's drawing of a state made from an entity (see
 * {@link RenderLivingEvent}). Pre and Post share one set of buffers, as with Forge; what listeners write into them is
 * handed to the frame's collector after Post (or at once when Pre is cancelled). The copy for 26.4, where the camera's
 * state moved to state.level.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class Client28LivingRenderMixin {
    /** The buffers of each drawing under way, shared by its Pre and Post as Forge's were; drawing nests (super.render). */
    @Unique
    private static final ArrayDeque<RenderCapture> universalcraft$drawing = new ArrayDeque<>();

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", at = @At("HEAD"), cancellable = true)
    private void universalcraft$pre(LivingEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo info) {
        if (!(ClientRenderStates.entity(state) instanceof LivingEntity entity)) return;
        RenderCapture buffers = new RenderCapture(collector);
        boolean cancelled = MinecraftForge.EVENT_BUS.post(new RenderLivingEvent.Pre<>(entity, (LivingEntityRenderer<?, ?, ?>) (Object) this,
                ClientRenderStates.partialTick(state), poseStack, buffers, state.lightCoords));
        if (cancelled) {
            buffers.submit();
            info.cancel();
        } else {
            universalcraft$drawing.push(buffers);
        }
    }

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", at = @At("RETURN"))
    private void universalcraft$post(LivingEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo info) {
        if (!(ClientRenderStates.entity(state) instanceof LivingEntity entity) || universalcraft$drawing.isEmpty()) return;
        RenderCapture buffers = universalcraft$drawing.pop();
        MinecraftForge.EVENT_BUS.post(new RenderLivingEvent.Post<>(entity, (LivingEntityRenderer<?, ?, ?>) (Object) this,
                ClientRenderStates.partialTick(state), poseStack, buffers, state.lightCoords));
        buffers.submit();
    }
}
