package dev.universalcraft.shim;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

/** tinkers11's 26.4-only shims (rules in tinkers11-26.rules). */
public final class T11Misc26 {
    private T11Misc26() { }

    /** Forge's broadcastBreakEvent(slot): the game's break of the item in the slot (26.4 takes the stack). */
    public static void broadcastBreak(LivingEntity entity, EquipmentSlot slot) {
        entity.onEquippedItemBroken(entity.getItemBySlot(slot), slot);
    }
}
