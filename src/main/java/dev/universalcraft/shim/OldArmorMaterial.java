package dev.universalcraft.shim;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Stands in for the interface ArmorMaterial of 1.20.1. It became a record in 1.20.5 (and moved to
 * world.item.equipment), so mods made before then that implement or call it are pointed here instead.
 */
public interface OldArmorMaterial {
    /** getDurabilityForType */
    int method_48402(OldArmorItem.Type type);
    /** getDefenseForType */
    int method_48403(OldArmorItem.Type type);
    /** getEnchantmentValue */
    int method_7699();
    /** getEquipSound */
    SoundEvent method_7698();
    /** getRepairIngredient */
    Ingredient method_7695();
    /** getName */
    String method_7694();
    /** getToughness */
    float method_7700();
    /** getKnockbackResistance */
    float method_24355();
}
