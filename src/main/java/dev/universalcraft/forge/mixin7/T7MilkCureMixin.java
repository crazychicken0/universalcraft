package dev.universalcraft.forge.mixin7;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.universalcraft.shim.T7Effects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.consume_effects.ClearAllStatusEffectsConsumeEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Forge's milk: drinking a milk bucket cures the effects it is a curative item of (LivingEntity.curePotionEffects)
 * instead of all effects. Milk is a consume effect since 1.21.4; other items clearing all effects are left as they are.
 */
@Mixin(ClearAllStatusEffectsConsumeEffect.class)
abstract class T7MilkCureMixin {
    @WrapOperation(method = "apply", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;removeAllEffects()Z"))
    private boolean universalcraft$cureWithMilk(LivingEntity entity, Operation<Boolean> original, @Local(argsOnly = true) ItemStack stack) {
        if (stack.getItem() != Items.MILK_BUCKET) return original.call(entity);
        return T7Effects.curePotionEffects(entity, stack);
    }
}