package dev.universalcraft.forge.hooks26;

import dev.universalcraft.forge.H26Hooks;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.PowderSnowBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forge asked the boots canWalkOnPowderedSnow where the game checks for leather boots. Boots whose class overrides
 * the hook and say yes walk; otherwise the game's own test runs, which for such boots is the entity type test alone.
 */
@Mixin(PowderSnowBlock.class)
abstract class H26PowderSnowMixin {
    @Inject(method = "canEntityWalkOnPowderSnow", at = @At("HEAD"), cancellable = true)
    private static void universalcraft$forgeBoots(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof LivingEntity living && H26Hooks.powderSnowBoots(living)) cir.setReturnValue(true);
    }
}
