package dev.universalcraft.render.mixin.client;

import dev.universalcraft.shim.NeoTicks;

import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** NeoForge's RenderFrameEvent, around each drawn frame. */
@Mixin(GameRenderer.class)
abstract class NeoFrameMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void universalcraft$preFrame(CallbackInfo ci) {
        NeoTicks.post("client.event.RenderFrameEvent$Pre", net.minecraft.client.Minecraft.getInstance().getDeltaTracker());
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void universalcraft$postFrame(CallbackInfo ci) {
        NeoTicks.post("client.event.RenderFrameEvent$Post", net.minecraft.client.Minecraft.getInstance().getDeltaTracker());
    }
}