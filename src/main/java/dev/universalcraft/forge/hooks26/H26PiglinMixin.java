package dev.universalcraft.forge.hooks26;

import dev.universalcraft.forge.H26Hooks;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Forge asked each armor piece makesPiglinsNeutral; armor whose class overrides it and says yes counts. */
@Mixin(PiglinAi.class)
abstract class H26PiglinMixin {
    @Inject(method = "isWearingSafeArmor", at = @At("HEAD"), cancellable = true)
    private static void universalcraft$forgeArmor(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
        if (H26Hooks.piglinNeutral(entity)) cir.setReturnValue(true);
    }
}
