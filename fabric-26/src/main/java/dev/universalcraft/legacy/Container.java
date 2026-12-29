package dev.universalcraft.legacy;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import java.util.List;

/** A container as 1.12.2 knew it; {@link PeerMenu} is its menu in the game. */
public abstract class Container {
    public final PeerMenu menu = new PeerMenu(this);
    public final List<net.minecraft.world.inventory.Slot> field_75151_b = menu.slots;
    public int field_75152_c = menu.containerId;
    /** The client's screen for this container. */
    public Object screen;

    public Slot func_75146_a(Slot slot) {
        menu.add(slot);
        return slot;
    }

    public Slot func_75139_a(int index) {
        return (Slot) menu.slots.get(index);
    }

    public abstract boolean func_75145_c(Player player);

    public ItemStack func_82846_b(Player player, int index) {
        return ItemStack.EMPTY;
    }

    public void func_75134_a(Player player) {
    }

    public void func_75142_b() {
        menu.broadcast();
    }

    public void func_75130_a(IInventory inventory) {
        func_75142_b();
    }

    public boolean func_75135_a(ItemStack stack, int from, int to, boolean backwards) {
        return menu.merge(stack, from, to, backwards);
    }

    public static int func_178144_a(TileEntity tile) {
        return tile instanceof IInventory inventory ? level(inventory) : 0;
    }

    private static int level(IInventory inventory) {
        int filled = 0;
        float share = 0;
        for (int i = 0; i < inventory.func_70302_i_(); i++) {
            ItemStack stack = inventory.func_70301_a(i);
            if (stack.isEmpty()) continue;
            share += (float) stack.getCount() / Math.min(inventory.func_70297_j_(), stack.getMaxStackSize());
            filled++;
        }
        return (int) (share / inventory.func_70302_i_() * 14) + (filled > 0 ? 1 : 0);
    }
}
