package net.minecraftforge.items.wrapper;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemHandlerHelper;

public class InvWrapper implements IItemHandlerModifiable {
    private final Container inv;

    public InvWrapper(Container inv) {
        this.inv = inv;
    }

    public Container getInv() {
        return inv;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (o == null || getClass() != o.getClass())
            return false;
        InvWrapper that = (InvWrapper) o;
        return this.inv == that.inv;
    }

    @Override
    public int hashCode() {
        return inv.hashCode();
    }

    @Override
    public int getSlots() {
        return inv.getContainerSize();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return inv.getItem(slot);
    }

    @Override
    public void setStackInSlot(int slot, ItemStack stack) {
        inv.setItem(slot, stack);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty())
            return ItemStack.EMPTY;

        ItemStack existing = inv.getItem(slot);

        int toInsert;
        if (!existing.isEmpty()) {
            if (!ItemHandlerHelper.canItemStacksStack(stack, existing))
                return stack;

            int room = Math.min(stack.getMaxStackSize(), getSlotLimit(slot)) - existing.getCount();
            if (room <= 0)
                return stack;

            if (!inv.canPlaceItem(slot, stack))
                return stack;

            toInsert = Math.min(room, stack.getCount());
        } else {
            if (!inv.canPlaceItem(slot, stack))
                return stack;

            toInsert = Math.min(stack.getCount(), Math.min(stack.getMaxStackSize(), getSlotLimit(slot)));
            if (toInsert <= 0)
                return stack;
        }

        if (!simulate) {
            if (existing.isEmpty()) {
                inv.setItem(slot, stack.copyWithCount(toInsert));
            } else {
                ItemStack copy = existing.copy();
                copy.grow(toInsert);
                inv.setItem(slot, copy);
            }
            inv.setChanged();
        }

        if (toInsert >= stack.getCount())
            return ItemStack.EMPTY;
        return ItemHandlerHelper.copyStackWithSize(stack, stack.getCount() - toInsert);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (amount == 0)
            return ItemStack.EMPTY;

        ItemStack existing = inv.getItem(slot);
        if (existing.isEmpty())
            return ItemStack.EMPTY;

        if (simulate) {
            return ItemHandlerHelper.copyStackWithSize(existing, Math.min(existing.getCount(), amount));
        }

        int toRemove = Math.min(existing.getCount(), amount);
        ItemStack removed = inv.removeItem(slot, toRemove);
        inv.setChanged();
        return removed;
    }

    @Override
    public int getSlotLimit(int slot) {
        return inv.getMaxStackSize();
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return inv.canPlaceItem(slot, stack);
    }
}
