package dev.universalcraft.forge.mixin9;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.universalcraft.forge.T9Looting;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.EnchantedCountIncreaseFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Forge's looting_enchant read LootContext.getLootingModifier, so LootingLevelEvent decides the Looting level here. */
@Mixin(EnchantedCountIncreaseFunction.class)
abstract class T9LootingCountMixin {
    @WrapOperation(method = "run", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getEnchantmentLevel(Lnet/minecraft/core/Holder;Lnet/minecraft/world/entity/LivingEntity;)I"))
    private int universalcraft$looting(Holder<Enchantment> enchantment, LivingEntity killer, Operation<Integer> original, @Local(argsOnly = true) LootContext context) {
        int level = original.call(enchantment, killer);
        return T9Looting.isLooting(enchantment) ? T9Looting.level(context, level) : level;
    }
}