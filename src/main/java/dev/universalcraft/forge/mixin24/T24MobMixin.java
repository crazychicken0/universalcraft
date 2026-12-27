package dev.universalcraft.forge.mixin24;

import dev.universalcraft.shim.T24Mobs;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** tinkers24: drop chances a mod wrote into the old arrays count when the game saves the mob or drops its things. */
@Mixin(Mob.class)
abstract class T24MobMixin {
    @Inject(method = {"addAdditionalSaveData", "dropCustomDeathLoot"}, at = @At("HEAD"))
    private void universalcraft$dropChances(CallbackInfo ci) {
        T24Mobs.syncDropChances((Mob) (Object) this);
    }
}