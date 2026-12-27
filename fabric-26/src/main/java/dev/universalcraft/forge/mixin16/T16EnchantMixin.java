package dev.universalcraft.forge.mixin16;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.universalcraft.forge.T16Hooks;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forge's EnchantmentHelper asked the item: getItemEnchantmentLevel its getEnchantmentLevel, runIterationOnItem (every
 * enchantment effect of a held or worn stack) its getAllEnchantments. Only items whose class overrides the hook.
 * The 26.4 copy: getItemEnchantmentLevel takes an ItemInstance here (stacks are asked; templates have no item hooks).
 */
@Mixin(EnchantmentHelper.class)
abstract class T16EnchantMixin {
    @Inject(method = "getItemEnchantmentLevel", at = @At("HEAD"), cancellable = true)
    private static void universalcraft$forgeLevel(Holder<Enchantment> enchantment, ItemInstance instance, CallbackInfoReturnable<Integer> cir) {
        if (instance instanceof ItemStack stack && T16Hooks.overridesLevel(stack)) cir.setReturnValue(T16Hooks.level(enchantment, stack));
    }

    @WrapOperation(method = "runIterationOnItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/enchantment/EnchantmentHelper$EnchantmentVisitor;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getOrDefault(Lnet/minecraft/core/component/DataComponentType;Ljava/lang/Object;)Ljava/lang/Object;"))
    private static Object universalcraft$forgeAll(ItemStack stack, DataComponentType<?> type, Object fallback, Operation<Object> original) {
        if (T16Hooks.overridesAll(stack)) return T16Hooks.all(stack);
        return original.call(stack, type, fallback);
    }

    @WrapOperation(method = "runIterationOnItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/enchantment/EnchantmentHelper$EnchantmentInSlotVisitor;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;get(Lnet/minecraft/core/component/DataComponentType;)Ljava/lang/Object;"))
    private static Object universalcraft$forgeAllInSlot(ItemStack stack, DataComponentType<?> type, Operation<Object> original) {
        if (T16Hooks.overridesAll(stack)) return T16Hooks.all(stack);
        return original.call(stack, type);
    }
}
