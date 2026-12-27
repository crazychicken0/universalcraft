package dev.universalcraft.screens33.hooks;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.universalcraft.shim.S33ItemAnswers;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantable;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** screens33: the enchanting table asks a mod item's own getEnchantmentValue (beside tinkers4's OldEnchantValueMixin). */
@Mixin(EnchantmentHelper.class)
abstract class S33EnchantMixin {
    @WrapOperation(method = {"getEnchantmentCost", "selectEnchantment"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;get(Lnet/minecraft/core/component/DataComponentType;)Ljava/lang/Object;"))
    private static Object universalcraft$modEnchantValue(ItemStack stack, DataComponentType<?> type, Operation<Object> original) {
        if (type == DataComponents.ENCHANTABLE && S33ItemAnswers.overrides(stack.getItem(), "universalcraft$enchantmentValue")) {
            int value = ((S33ItemAnswers) stack.getItem()).universalcraft$enchantmentValue();
            return value > 0 ? new Enchantable(value) : null;
        }
        return original.call(stack, type);
    }
}