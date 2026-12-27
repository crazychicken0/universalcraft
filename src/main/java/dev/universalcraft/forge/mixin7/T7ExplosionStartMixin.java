package dev.universalcraft.forge.mixin7;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ServerExplosion;
import net.minecraftforge.event.ForgeEventFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Forge's ExplosionEvent.Start for the game's explosions: after the explosion is made, before it explodes; cancelling stops it. */
@Mixin(ServerLevel.class)
abstract class T7ExplosionStartMixin {
    @Inject(method = "explode", cancellable = true, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/ServerExplosion;explode()I"))
    private void universalcraft$explosionStart(CallbackInfo ci, @Local ServerExplosion explosion) {
        if (ForgeEventFactory.onExplosionStart((ServerLevel) (Object) this, explosion)) ci.cancel();
    }
}