package dev.universalcraft.forge.mixin10;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.universalcraft.forge.T10Living;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Forge's LivingVisibilityEvent on what getVisibilityPercent returns (ForgeHooks.getEntityVisibilityMultiplier). 26.4, where it also takes the level; Forge applied the multiplier before 26.4 clamps the result to 0..10, here it is applied after. */
@Mixin(LivingEntity.class)
abstract class T10VisibilityMixin {
    @ModifyReturnValue(method = "getVisibilityPercent", at = @At("RETURN"))
    private double universalcraft$visibility(double visibility, @Local(argsOnly = true) Entity looking) {
        return T10Living.getEntityVisibilityMultiplier((LivingEntity) (Object) this, looking, visibility);
    }
}