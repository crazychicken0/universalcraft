package dev.universalcraft.shim;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

/**
 * tinkers23: the game's Equipable, gone since 1.21.2, under the names mods use. T23EquipMixin puts items (and block
 * items of blocks) that implement it in their slot. No equip sound is played: that comes from a data component.
 */
public interface T23Equipable {
    /** getEquipmentSlot */
    EquipmentSlot method_7685();

    /** getEquipSound */
    default SoundEvent method_31570() {
        return SoundEvents.ARMOR_EQUIP_GENERIC.value();
    }

    /** The slot of a stack whose item, or whose block item's block, is Equipable; else null. */
    static EquipmentSlot slot(ItemStack stack) {
        if (stack.getItem() instanceof T23Equipable e) return e.method_7685();
        return stack.getItem() instanceof BlockItem item && item.getBlock() instanceof T23Equipable e ? e.method_7685() : null;
    }
}