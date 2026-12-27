// Parts of this file follow Minecraft Forge (LGPL-2.1-only), Copyright (c) Forge Development LLC and contributors.
// Changed for UniversalCraft; see THIRD-PARTY.md.
package net.minecraftforge.items.wrapper;

import java.util.Objects;
import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemHandlerHelper;

public class SidedInvWrapper implements IItemHandlerModifiable {
    protected final WorldlyContainer inv;
    protected final Direction side;

    @SuppressWarnings("unchecked")
    public static LazyOptional<IItemHandlerModifiable>[] create(WorldlyContainer inv, Direction... sides) {
        LazyOptional<IItemHandlerModifiable>[] ret = new LazyOptional[sides.length];
        for (int x = 0; x < sides.length; x++) {
            final Direction side = sides[x];
            ret[x] = LazyOptional.of(() -> new SidedInvWrapper(inv, side));
        }
        return ret;
    }

    public SidedInvWrapper(WorldlyContainer inv, Direction side) {
        this.inv = inv;
        this.side = side;
    }

    public static int getSlot(WorldlyContainer inv, int slot, Direction side) {
        int[] slots = inv.getSlotsForFace(side);
        if (slot >= 0 && slot < slots.length)
            return slots[slot];
        return -1;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (o == null || getClass() != o.getClass())
            return false;
        SidedInvWrapper that = (SidedInvWrapper) o;
        return this.inv == that.inv && this.side == that.side;
    }

    @Override
    public int hashCode() {
        return Objects.hash(inv, side);
    }

    @Override
    public int getSlots() {
        return inv.getSlotsForFace(side).length;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        if (slot < 0 || slot >= getSlots())
            return ItemStack.EMPTY;
        int invSlot = getSlot(inv, slot, side);
        if (invSlot < 0)
            return ItemStack.EMPTY;
        return inv.getItem(invSlot);
    }

    @Override
    public void setStackInSlot(int slot, ItemStack stack) {
        if (slot < 0 || slot >= getSlots())
            return;
        int invSlot = getSlot(inv, slot, side);
        if (invSlot < 0)
            return;
        inv.setItem(invSlot, stack);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty())
            return ItemStack.EMPTY;

        if (slot < 0 || slot >= getSlots())
            return stack;

        int invSlot = getSlot(inv, slot, side);
        if (invSlot < 0)
            return stack;

        if (!inv.canPlaceItemThroughFace(invSlot, stack, side) || !inv.canPlaceItem(invSlot, stack))
            return stack;

        ItemStack existing = inv.getItem(invSlot);

        int limit = Math.min(getSlotLimit(slot), stack.getMaxStackSize());

        if (!existing.isEmpty()) {
            if (!ItemHandlerHelper.canItemStacksStack(stack, existing))
                return stack;

            limit -= existing.getCount();
        }

        if (limit <= 0)
            return stack;

        boolean reachedLimit = stack.getCount() > limit;

        if (!simulate) {
            if (existing.isEmpty()) {
                inv.setItem(invSlot, reachedLimit ? ItemHandlerHelper.copyStackWithSize(stack, limit) : stack);
            } else {
                existing.grow(reachedLimit ? limit : stack.getCount());
            }
            inv.setChanged();
        }

        return reachedLimit ? ItemHandlerHelper.copyStackWithSize(stack, stack.getCount() - limit) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (amount == 0)
            return ItemStack.EMPTY;

        if (slot < 0 || slot >= getSlots())
            return ItemStack.EMPTY;

        int invSlot = getSlot(inv, slot, side);
        if (invSlot < 0)
            return ItemStack.EMPTY;

        ItemStack existing = inv.getItem(invSlot);
        if (existing.isEmpty())
            return ItemStack.EMPTY;

        if (!inv.canTakeItemThroughFace(invSlot, existing, side))
            return ItemStack.EMPTY;

        int toExtract = Math.min(amount, existing.getMaxStackSize());

        if (existing.getCount() <= toExtract) {
            if (!simulate) {
                inv.setItem(invSlot, ItemStack.EMPTY);
                inv.setChanged();
                return existing;
            } else {
                return existing.copy();
            }
        } else {
            if (!simulate) {
                inv.setItem(invSlot, ItemHandlerHelper.copyStackWithSize(existing, existing.getCount() - toExtract));
                inv.setChanged();
            }
            return ItemHandlerHelper.copyStackWithSize(existing, toExtract);
        }
    }

    @Override
    public int getSlotLimit(int slot) {
        return inv.getMaxStackSize();
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        if (slot < 0 || slot >= getSlots())
            return false;
        int invSlot = getSlot(inv, slot, side);
        if (invSlot < 0)
            return false;
        return inv.canPlaceItem(invSlot, stack);
    }
}
