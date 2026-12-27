package dev.universalcraft.shim;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

/** tinkers23 (26.4): the copy under the names a mod's members get here. */
public interface T23Equipable {
    EquipmentSlot getEquipmentSlot();

    default SoundEvent getEquipSound() {
        return SoundEvents.ARMOR_EQUIP_GENERIC.value();
    }

    static EquipmentSlot slot(ItemStack stack) {
        if (stack.getItem() instanceof T23Equipable e) return e.getEquipmentSlot();
        return stack.getItem() instanceof BlockItem item && item.getBlock() instanceof T23Equipable e ? e.getEquipmentSlot() : null;
    }
}