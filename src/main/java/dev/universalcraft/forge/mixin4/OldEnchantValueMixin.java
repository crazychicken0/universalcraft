package dev.universalcraft.forge.mixin4;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.universalcraft.shim.OldItemParts;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantable;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The enchanting table's cost and its choice of enchantments took item.getEnchantmentValue() in 1.20.1, where 0 or
 * less meant none; the stand-ins of TieredItem and ArmorItem (and items extending them) are asked so again.
 */
@Mixin(EnchantmentHelper.class)
abstract class OldEnchantValueMixin {
    @WrapOperation(method = {"getEnchantmentCost", "selectEnchantment"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;get(Lnet/minecraft/core/component/DataComponentType;)Ljava/lang/Object;"))
    private static Object universalcraft$oldEnchantValue(ItemStack stack, DataComponentType<?> type, Operation<Object> original) {
        if (type == DataComponents.ENCHANTABLE && stack.getItem() instanceof OldItemParts.Answers old) {
            int value = old.universalcraft$enchantmentValue();
            return value > 0 ? new Enchantable(value) : null;
        }
        return original.call(stack, type);
    }
}
