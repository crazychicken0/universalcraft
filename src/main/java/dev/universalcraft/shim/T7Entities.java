package dev.universalcraft.shim;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

/** Entity calls of tinkers7's rules that differ between targets; fabric-26 has its own copy of this class. */
public final class T7Entities {
    private T7Entities() { }

    /** LivingEntity.broadcastBreakEvent(InteractionHand): tells watchers the item in that hand broke. */
    public static void broadcastBreakHand(LivingEntity e, InteractionHand hand) {
        EquipmentSlot slot = hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
        e.onEquippedItemBroken(e.getItemBySlot(slot).getItem(), slot);
    }

    /** LivingEntity.broadcastBreakEvent(EquipmentSlot). */
    public static void broadcastBreakSlot(LivingEntity e, EquipmentSlot slot) {
        e.onEquippedItemBroken(e.getItemBySlot(slot).getItem(), slot);
    }
}