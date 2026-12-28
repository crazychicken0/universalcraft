package dev.universalcraft.legacy.forge.items;

import net.minecraft.world.item.ItemStack;

public interface IItemHandler {
    int getSlots();

    ItemStack getStackInSlot(int slot);

    int getSlotLimit(int slot);
}
