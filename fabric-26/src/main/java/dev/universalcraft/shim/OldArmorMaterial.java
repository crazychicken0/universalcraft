package dev.universalcraft.shim;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Stands in for the interface ArmorMaterial of 1.20.1. It became a record in 1.20.5 (and moved to
 * world.item.equipment), so mods made before then that implement or call it are pointed here instead.
 */
public interface OldArmorMaterial {
    int getDurabilityForType(OldArmorItem.Type type);
    int getDefenseForType(OldArmorItem.Type type);
    int getEnchantmentValue();
    SoundEvent getEquipSound();
    Ingredient getRepairIngredient();
    String getName();
    float getToughness();
    float getKnockbackResistance();
}
