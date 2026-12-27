package dev.universalcraft.shim;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Stands in for TieredItem, removed in 1.21.2. As in 1.20.1 the tier gives the item its durability (unless the
 * properties have one), its enchantability and its repair material; the copy for 26.4 keeps 1.20.1's member names.
 */
public class OldTieredItem extends Item implements OldItemParts.Answers {
    private final OldTier tier;

    public OldTieredItem(OldTier tier, Item.Properties properties) {
        super(OldItemParts.enchantable(OldItemParts.defaultDurability(properties, tier.getUses()), tier.getEnchantmentValue()));
        this.tier = tier;
    }
    public OldTier getTier() {
        return tier;
    }
    public int getEnchantmentValue() {
        return tier.getEnchantmentValue();
    }

    /** isEnchantable(ItemStack) */
    public boolean isEnchantable(ItemStack stack) {
        return OldItemParts.oldIsEnchantable(this);
    }

    /** isValidRepairItem: the tier's repair material (Item's own answer was no). */
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return tier.getRepairIngredient().test(repair);
    }

    @Override public boolean universalcraft$isEnchantable(ItemStack stack) { return isEnchantable(stack); }
    @Override public int universalcraft$enchantmentValue() { return getEnchantmentValue(); }
    @Override public boolean universalcraft$isValidRepairItem(ItemStack stack, ItemStack repair) { return isValidRepairItem(stack, repair); }
}
