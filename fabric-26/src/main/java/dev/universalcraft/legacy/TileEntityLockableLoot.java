package dev.universalcraft.legacy;

import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** A tile entity with a list of stacks. Loot tables are not supported: its loot methods find none. */
public abstract class TileEntityLockableLoot extends TileEntity implements IInventory {
    public String field_190577_o;

    public abstract NonNullList<ItemStack> func_190576_q();

    public void func_184281_d(Player player) {
    }

    public boolean func_184283_b(CompoundTag tag) {
        return false;
    }

    public boolean func_184282_c(CompoundTag tag) {
        return false;
    }

    public void func_190575_a(String name) {
        field_190577_o = name;
    }

    public boolean func_174893_q_() {
        return false;
    }

    public Container func_174876_a(net.minecraft.world.entity.player.Inventory inventory, Player player) {
        return null;
    }

    @Override
    public boolean func_145818_k_() {
        return field_190577_o != null && !field_190577_o.isEmpty();
    }

    @Override
    public boolean func_191420_l() {
        return func_190576_q().stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack func_70301_a(int slot) {
        return func_190576_q().get(slot);
    }

    @Override
    public ItemStack func_70298_a(int slot, int count) {
        ItemStack out = slot < 0 || slot >= func_190576_q().size() || count <= 0 ? ItemStack.EMPTY : func_190576_q().get(slot).split(count);
        if (!out.isEmpty()) func_70296_d();
        return out;
    }

    @Override
    public ItemStack func_70304_b(int slot) {
        ItemStack out = func_190576_q().get(slot);
        func_190576_q().set(slot, ItemStack.EMPTY);
        return out;
    }

    @Override
    public void func_70299_a(int slot, ItemStack stack) {
        func_190576_q().set(slot, stack);
        if (stack.getCount() > func_70297_j_()) stack.setCount(func_70297_j_());
        func_70296_d();
    }

    @Override
    public int func_70297_j_() {
        return 64;
    }

    @Override
    public boolean func_70300_a(Player player) {
        return field_145850_b.getBlockEntity(field_174879_c) == host && player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(field_174879_c)) <= 64;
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
        func_190576_q().clear();
    }
}
