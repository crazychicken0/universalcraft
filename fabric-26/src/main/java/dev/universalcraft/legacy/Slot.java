package dev.universalcraft.legacy;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** A slot is the game's own with the old names on it: it is no registry object, so it needs no peer. */
public class Slot extends net.minecraft.world.inventory.Slot {
    public int field_75222_d;
    public int field_75223_e;
    public int field_75221_f;

    public Slot(IInventory inventory, int index, int x, int y) {
        super(Inventories.of(inventory), index, x, y, section(Inventories.of(inventory), index));
        field_75223_e = x;
        field_75221_f = y;
    }

    /** 26.4 sorts slots by what they are part of; only the player's own are told apart here. */
    private static Section section(net.minecraft.world.Container container, int index) {
        if (!(container instanceof net.minecraft.world.entity.player.Inventory)) return Section.CONTAINER;
        return index < 9 ? Section.HOTBAR : Section.INVENTORY;
    }

    public boolean func_75214_a(ItemStack stack) {
        return true;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return Legacy.guard("slot " + getClass().getName() + " mayPlace", false, () -> func_75214_a(stack));
    }

    public boolean func_82869_a(Player player) {
        return true;
    }

    @Override
    public boolean mayPickup(Player player) {
        return Legacy.guard("slot " + getClass().getName() + " mayPickup", false, () -> func_82869_a(player));
    }

    public int func_75219_a() {
        return container.getMaxStackSize();
    }

    @Override
    public int getMaxStackSize() {
        return func_75219_a();
    }

    public ItemStack func_75211_c() {
        return getItem();
    }

    public void func_75215_d(ItemStack stack) {
        set(stack);
    }

    public boolean func_75216_d() {
        return hasItem();
    }

    public void func_75218_e() {
        setChanged();
    }

    public String func_178171_c() {
        return null;
    }

    public void func_75220_a(ItemStack now, ItemStack before) {
        onQuickCraft(now, before);
    }

    public ItemStack func_190901_a(Player player, ItemStack stack) {
        super.onTake(player, stack);
        return stack;
    }

    @Override
    public void onTake(Player player, ItemStack stack) {
        Legacy.guard("slot " + getClass().getName() + " onTake", () -> func_190901_a(player, stack));
    }
}
