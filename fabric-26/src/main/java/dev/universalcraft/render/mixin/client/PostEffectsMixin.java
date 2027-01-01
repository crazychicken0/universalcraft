package dev.universalcraft.render.mixin.client;

import dev.universalcraft.shim.MoonlightPostEffects;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class PostEffectsMixin {
    @Inject(method = "update", at = @At("RETURN"))
    private void universalcraft$appendPostEffects(DeltaTracker delta, CallbackInfo ci) {
        MoonlightPostEffects.append((GameRenderer) (Object) this);
    }
}
