package dev.universalcraft.legacy;

import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class InventoryBasic implements IInventory {
    private final String name;
    private final NonNullList<ItemStack> items;

    public InventoryBasic(String name, boolean custom, int size) {
        this.name = name;
        this.items = NonNullList.withSize(size, ItemStack.EMPTY);
    }

    @Override
    public String func_70005_c_() {
        return name;
    }

    @Override
    public int func_70302_i_() {
        return items.size();
    }

    @Override
    public boolean func_191420_l() {
        return items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack func_70301_a(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack func_70298_a(int slot, int count) {
        return items.get(slot).split(count);
    }

    @Override
    public ItemStack func_70304_b(int slot) {
        return items.set(slot, ItemStack.EMPTY);
    }

    @Override
    public void func_70299_a(int slot, ItemStack stack) {
        items.set(slot, stack);
    }

    @Override
    public int func_70297_j_() {
        return 64;
    }

    @Override
    public void func_70296_d() {
    }

    @Override
    public boolean func_70300_a(Player player) {
        return true;
    }

    @Override
    public void func_174889_b(Player player) {
    }

    @Override
    public void func_174886_c(Player player) {
    }

    @Override
    public boolean func_94041_b(int slot, ItemStack stack) {
        return true;
    }

    @Override
    public int func_174887_a_(int id) {
        return 0;
    }

    @Override
    public void func_174885_b(int id, int value) {
    }

    @Override
    public int func_174890_g() {
        return 0;
    }

    @Override
    public void func_174888_l() {
        items.clear();
    }
}
