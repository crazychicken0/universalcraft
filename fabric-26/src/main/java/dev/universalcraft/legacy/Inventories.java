package dev.universalcraft.legacy;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import java.util.Map;
import java.util.WeakHashMap;

/** Old inventories as the game's containers. The game's own containers are handed to old code as they are. */
public final class Inventories {
    private static final Map<IInventory, Container> VIEWS = new WeakHashMap<>();

    public static Container of(IInventory inventory) {
        if ((Object) inventory instanceof Container game) return game;
        if ((Object) inventory instanceof TileEntity tile && tile.host instanceof Container game) return game;
        return VIEWS.computeIfAbsent(inventory, View::new);
    }

    private record View(java.lang.ref.WeakReference<IInventory> ref) implements Container {
        View(IInventory inventory) {
            this(new java.lang.ref.WeakReference<>(inventory));
        }

        @Override
        public int getContainerSize() {
            return ref.get().func_70302_i_();
        }

        @Override
        public boolean isEmpty() {
            return ref.get().func_191420_l();
        }

        @Override
        public ItemStack getItem(int slot) {
            return ref.get().func_70301_a(slot);
        }

        @Override
        public ItemStack removeItem(int slot, int count) {
            return ref.get().func_70298_a(slot, count);
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            return ref.get().func_70304_b(slot);
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            ref.get().func_70299_a(slot, stack);
        }

        @Override
        public int getMaxStackSize() {
            return ref.get().func_70297_j_();
        }

        @Override
        public void setChanged() {
            ref.get().func_70296_d();
        }

        @Override
        public boolean stillValid(Player player) {
            return ref.get().func_70300_a(player);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return ref.get().func_94041_b(slot, stack);
        }

        @Override
        public void clearContent() {
            ref.get().func_174888_l();
        }
    }
}
