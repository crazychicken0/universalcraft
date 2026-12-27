package dev.universalcraft.forge.mixin16;

import dev.universalcraft.forge.T16Hooks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Forge's minecart told the rail it moved along (onMinecartPass) on each server move along a track; the game's
 * moveAlongTrack (both minecart behaviours) now runs where Forge's did, so the rail under the cart is asked first.
 */
@Mixin(AbstractMinecart.class)
abstract class T16MinecartMixin {
    @Inject(method = "moveAlongTrack", at = @At("HEAD"))
    private void universalcraft$railPass(ServerLevel level, CallbackInfo ci) {
        T16Hooks.railPass((AbstractMinecart) (Object) this, level);
    }
}
