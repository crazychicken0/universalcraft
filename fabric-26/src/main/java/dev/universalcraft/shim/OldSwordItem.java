package dev.universalcraft.shim;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.Weapon;

/** Stands in for SwordItem, removed in 1.21.5: a tiered item that wears by one point for each hit. */
public class OldSwordItem extends OldTieredItem {
    public OldSwordItem(OldTier tier, Item.Properties properties) {
        super(tier, properties.component(DataComponents.WEAPON, new Weapon(1)));
    }

    public static net.minecraft.world.item.component.ItemAttributeModifiers createAttributes(OldTier tier, int damage, float speed) {
        return NeoCalls.toolAttributes(tier, damage, speed);
    }

    public static net.minecraft.world.item.component.ItemAttributeModifiers createAttributes(OldTier tier, float damage, float speed) {
        return NeoCalls.toolAttributes(tier, damage, speed);
    }
}
