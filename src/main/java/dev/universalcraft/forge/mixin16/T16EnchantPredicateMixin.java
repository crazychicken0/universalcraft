package dev.universalcraft.forge.mixin16;

import dev.universalcraft.forge.T16Hooks;
import net.minecraft.advancements.critereon.SingleComponentItemPredicate;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.predicates.EnchantmentsPredicate;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Forge's ItemPredicate read a stack's enchantments through getAllEnchantments (loot tables' silk touch and fortune
 * checks, advancements). Its successor is the "enchantments" item predicate: for a stack whose item overrides the hook
 * it now matches against the item's answer; everything else goes the game's way (the interface default it replaces).
 * The mixin implements the interface so that the method is remapped with it (intermediary names on 1.21.10).
 */
@Mixin(EnchantmentsPredicate.Enchantments.class)
abstract class T16EnchantPredicateMixin implements SingleComponentItemPredicate<ItemEnchantments> {
    @Override
    public boolean matches(DataComponentGetter getter) {
        EnchantmentsPredicate self = (EnchantmentsPredicate) (Object) this;
        ItemEnchantments value = getter instanceof ItemStack stack && T16Hooks.overridesAll(stack)
                ? T16Hooks.all(stack) : getter.get(DataComponents.ENCHANTMENTS);
        return value != null && self.matches(value);
    }
}
