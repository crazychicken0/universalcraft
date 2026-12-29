package dev.universalcraft.shim;

import net.minecraft.world.item.Item;

/** 1.20.1's DyeableArmorItem: the armour works; dyeing it does not. */
public class OldDyeableArmorItem extends OldArmorItem {
    public OldDyeableArmorItem(OldArmorMaterial material, Type type, Item.Properties properties) {
        super(material, type, properties);
    }
}