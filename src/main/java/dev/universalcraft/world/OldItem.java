package dev.universalcraft.world;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Every item. */
public interface OldItem {
    void universalcraft$inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected);
}
