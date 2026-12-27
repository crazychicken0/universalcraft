package dev.universalcraft.forge;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** What the game does when a held item breaks, for Forge's damageItem callback. fabric-26 has its own copy. */
public final class ForgeBreak {
    private ForgeBreak() { }

    public static void broken(LivingEntity holder, ItemStack stack, EquipmentSlot slot) {
        holder.onEquippedItemBroken(stack.getItem(), slot);
    }
}