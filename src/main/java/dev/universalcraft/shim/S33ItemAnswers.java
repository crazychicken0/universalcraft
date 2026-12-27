package dev.universalcraft.shim;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantable;
import net.minecraft.world.item.enchantment.Repairable;

/**
 * screens33: 1.20.1's Item.getEnchantmentValue() and isValidRepairItem(), which the game answers from data components
 * now. Every item has these (S33ItemMixin) with the components' answer; a mod's override gets a bridge to them
 * (adapt rules in screens33.rules) and is asked by the anvil and the enchanting table (S33ItemStackMixin, S33EnchantMixin).
 */
public interface S33ItemAnswers {
    int universalcraft$enchantmentValue();

    boolean universalcraft$isValidRepairItem(ItemStack stack, ItemStack repair);

    static int enchantmentComponent(net.minecraft.world.item.Item item) {
        Enchantable e = item.components().get(DataComponents.ENCHANTABLE);
        return e == null ? 0 : e.value();
    }

    static boolean repairComponent(ItemStack stack, ItemStack repair) {
        Repairable r = stack.get(DataComponents.REPAIRABLE);
        return r != null && r.isValidRepairItem(repair);
    }

    /** Whether a mod's own class (not one of the stand-ins, which have their own mixins) answers either question. */
    static boolean overrides(Object item, String name, Class<?>... parameters) {
        return !(item instanceof OldItemParts.Answers) && item instanceof net.minecraft.world.item.Item i
                && dev.universalcraft.forge.ForgeItemHooks.overrides(i, name, parameters);
    }
}