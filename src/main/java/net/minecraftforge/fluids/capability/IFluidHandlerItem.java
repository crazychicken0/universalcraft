package net.minecraftforge.fluids.capability;

import net.minecraft.world.item.ItemStack;

/** A fluid handler for an item; filling or draining may replace the item, which {@link #getContainer} then returns. */
public interface IFluidHandlerItem extends IFluidHandler {
    ItemStack getContainer();
}
