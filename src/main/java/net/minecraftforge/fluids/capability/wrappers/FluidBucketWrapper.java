package net.minecraftforge.fluids.capability.wrappers;

import net.minecraft.core.Direction;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;

/** A bucket as a one-bucket tank: filling or emptying it swaps the item. Milk is a fluid only once a mod enabled it (ForgeMod.enableMilkFluid), as in Forge. */
public class FluidBucketWrapper implements IFluidHandlerItem, ICapabilityProvider {
    private final LazyOptional<IFluidHandlerItem> holder = LazyOptional.of(() -> this);
    protected ItemStack container;

    public FluidBucketWrapper(ItemStack container) {
        this.container = container;
    }

    @Override
    public ItemStack getContainer() {
        return container;
    }

    public boolean canFillFluidType(FluidStack fluid) {
        if (fluid.getFluid() == Fluids.WATER || fluid.getFluid() == Fluids.LAVA) return true;
        return !dev.universalcraft.forge.ForgeFluids.type(fluid.getFluid()).getBucket(fluid).isEmpty();
    }

    public FluidStack getFluid() {
        if (container.getItem() instanceof BucketItem bucket && bucket.getContent() != Fluids.EMPTY) {
            return new FluidStack(bucket.getContent(), FluidType.BUCKET_VOLUME);
        }
        // tinkers15: as in Forge, a milk bucket holds milk once a mod enabled the milk fluid
        net.minecraft.world.level.material.Fluid milk = dev.universalcraft.forge.T15Milk.fluid();
        if (milk != null && container.getItem() == Items.MILK_BUCKET) return new FluidStack(milk, FluidType.BUCKET_VOLUME);
        return FluidStack.EMPTY;
    }

    protected void setFluid(FluidStack fluid) {
        container = fluid.isEmpty() ? new ItemStack(Items.BUCKET)
                : dev.universalcraft.forge.ForgeFluids.type(fluid.getFluid()).getBucket(fluid);
    }

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return getFluid();
    }

    @Override
    public int getTankCapacity(int tank) {
        return FluidType.BUCKET_VOLUME;
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return true;
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (container.getCount() != 1 || resource.getAmount() < FluidType.BUCKET_VOLUME || container.getItem() == Items.MILK_BUCKET
                || !getFluid().isEmpty() || !canFillFluidType(resource)) return 0;
        if (action.execute()) setFluid(resource);
        return FluidType.BUCKET_VOLUME;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (container.getCount() != 1 || resource.getAmount() < FluidType.BUCKET_VOLUME) return FluidStack.EMPTY;
        FluidStack held = getFluid();
        if (held.isEmpty() || !held.isFluidEqual(resource)) return FluidStack.EMPTY;
        if (action.execute()) setFluid(FluidStack.EMPTY);
        return held;
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        if (container.getCount() != 1 || maxDrain < FluidType.BUCKET_VOLUME) return FluidStack.EMPTY;
        FluidStack held = getFluid();
        if (held.isEmpty()) return FluidStack.EMPTY;
        if (action.execute()) setFluid(FluidStack.EMPTY);
        return held;
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction facing) {
        return ForgeCapabilities.FLUID_HANDLER_ITEM.orEmpty(capability, holder);
    }
}
