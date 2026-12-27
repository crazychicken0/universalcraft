package net.minecraftforge.items;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * mantle27, the copy for 26.4 (its slots name their section; the 1.21.10 copy has the rest): Forge's menu slot over an item handler. The slot's container is an empty one; every read and write goes to
 * the handler's slot at this index instead, and the limits come from what the handler would accept.
 */
public class SlotItemHandler extends Slot {
    private static final Container EMPTY = new SimpleContainer(0);
    private final IItemHandler itemHandler;
    private final int index;

    public SlotItemHandler(IItemHandler itemHandler, int index, int xPosition, int yPosition) {
        super(EMPTY, index, xPosition, yPosition, dev.universalcraft.shim.Compat26.containerSection());
        this.itemHandler = itemHandler;
        this.index = index;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return !stack.isEmpty() && itemHandler.isItemValid(index, stack);
    }

    @Override
    public ItemStack getItem() {
        return getItemHandler().getStackInSlot(index);
    }

    @Override
    public void set(ItemStack stack) {
        ((IItemHandlerModifiable) getItemHandler()).setStackInSlot(index, stack);
        setChanged();
    }

    /** Forge's Slot.initialize: set from the network, without the player's side effects. */
    public void initialize(ItemStack stack) {
        ((IItemHandlerModifiable) getItemHandler()).setStackInSlot(index, stack);
        setChanged();
    }

    @Override
    public void onQuickCraft(ItemStack oldStack, ItemStack newStack) { }

    @Override
    public int getMaxStackSize() {
        return itemHandler.getSlotLimit(index);
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        ItemStack full = stack.copy();
        int max = stack.getMaxStackSize();
        full.setCount(max);
        IItemHandler handler = getItemHandler();
        ItemStack current = handler.getStackInSlot(index);
        if (handler instanceof IItemHandlerModifiable modifiable) {
            modifiable.setStackInSlot(index, ItemStack.EMPTY);
            ItemStack left = modifiable.insertItem(index, full, true);
            modifiable.setStackInSlot(index, current);
            return max - left.getCount();
        }
        ItemStack left = handler.insertItem(index, full, true);
        return current.getCount() + max - left.getCount();
    }

    @Override
    public boolean mayPickup(Player player) {
        return !getItemHandler().extractItem(index, 1, true).isEmpty();
    }

    @Override
    public ItemStack remove(int amount) {
        return getItemHandler().extractItem(index, amount, false);
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    /** Forge's Slot.isSameInventory. */
    public boolean isSameInventory(Slot other) {
        return other instanceof SlotItemHandler s && s.getItemHandler() == itemHandler;
    }
}
