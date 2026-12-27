package dev.universalcraft.shim;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Stands in for TieredItem, removed in 1.21.2. As in 1.20.1 the tier gives the item its durability (unless the
 * properties have one), its enchantability and its repair material; the members have the names mods use.
 */
public class OldTieredItem extends Item implements OldItemParts.Answers {
    private final OldTier field_8921;

    public OldTieredItem(OldTier tier, Item.Properties properties) {
        super(OldItemParts.enchantable(OldItemParts.defaultDurability(properties, tier.method_8025()), tier.method_8026()));
        this.field_8921 = tier;
    }

    /** getTier */
    public OldTier method_8022() {
        return field_8921;
    }

    /** getEnchantmentValue */
    public int method_7837() {
        return field_8921.method_8026();
    }

    /** isEnchantable(ItemStack) */
    public boolean method_7870(ItemStack stack) {
        return OldItemParts.oldIsEnchantable(this);
    }

    /** isValidRepairItem: the tier's repair material (Item's own answer was no). */
    public boolean method_7878(ItemStack stack, ItemStack repair) {
        return field_8921.method_8023().test(repair);
    }

    @Override public boolean universalcraft$isEnchantable(ItemStack stack) { return method_7870(stack); }
    @Override public int universalcraft$enchantmentValue() { return method_7837(); }
    @Override public boolean universalcraft$isValidRepairItem(ItemStack stack, ItemStack repair) { return method_7878(stack, repair); }
}
