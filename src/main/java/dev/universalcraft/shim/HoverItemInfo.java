package dev.universalcraft.shim;

import net.minecraft.world.item.ItemStack;

/** Stands in for HoverEvent.ItemStackInfo, removed in 1.21.5. */
public class HoverItemInfo {
    final ItemStack item;

    public HoverItemInfo(ItemStack item) { this.item = item.copy(); }

    /** getItemStack */
    public ItemStack method_27683() { return item; }

    @Override public boolean equals(Object o) { return o instanceof HoverItemInfo i && ItemStack.matches(item, i.item); }
    @Override public int hashCode() { return ItemStack.hashItemAndComponents(item); }
}