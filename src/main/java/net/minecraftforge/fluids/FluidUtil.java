package net.minecraftforge.fluids;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;

import java.util.Optional;

/** The part of Forge's fluid helpers that only reads; the helpers that move fluid around in the world are not offered yet. */
public class FluidUtil {
    private FluidUtil() { }

    public static LazyOptional<IFluidHandlerItem> getFluidHandler(ItemStack itemStack) {
        return dev.universalcraft.forge.ForgeCaps.item(itemStack, ForgeCapabilities.FLUID_HANDLER_ITEM, null);
    }

    public static Optional<FluidStack> getFluidContained(ItemStack container) {
        if (container.isEmpty()) return Optional.empty();
        ItemStack one = container.copyWithCount(1);
        Optional<FluidStack> contained = getFluidHandler(one).map(h -> h.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE));
        return contained.isPresent() && !contained.get().isEmpty() ? contained : Optional.empty();
    }
}
