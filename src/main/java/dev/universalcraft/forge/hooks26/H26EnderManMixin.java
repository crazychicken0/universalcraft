package dev.universalcraft.forge.hooks26;

import dev.universalcraft.forge.H26Hooks;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Forge asked the helmet isEnderMask where the game checks for a carved pumpkin: a mask is never stared at through. */
@Mixin(EnderMan.class)
abstract class H26EnderManMixin {
    @Inject(method = "isBeingStaredBy", at = @At("HEAD"), cancellable = true)
    private void universalcraft$forgeMask(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (H26Hooks.enderMask(player, (EnderMan) (Object) this)) cir.setReturnValue(false);
    }
}
