package dev.universalcraft.legacy.mixin;

import dev.universalcraft.legacy.IInventory;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import org.spongepowered.asm.mixin.Mixin;

/** To 1.12.2 code the player's inventory and the game's chests are {@code IInventory}s as well. */
@Mixin({Inventory.class, SimpleContainer.class, BaseContainerBlockEntity.class})
public abstract class OldInventoryMixin implements IInventory {
    @Override
    public int func_70302_i_() {
        return ((Container) (Object) this).getContainerSize();
    }

    @Override
    public boolean func_191420_l() {
        return ((Container) (Object) this).isEmpty();
    }

    @Override
    public ItemStack func_70301_a(int slot) {
        return ((Container) (Object) this).getItem(slot);
    }

    @Override
    public ItemStack func_70298_a(int slot, int count) {
        return ((Container) (Object) this).removeItem(slot, count);
    }

    @Override
    public ItemStack func_70304_b(int slot) {
        return ((Container) (Object) this).removeItemNoUpdate(slot);
    }

    @Override
    public void func_70299_a(int slot, ItemStack stack) {
        ((Container) (Object) this).setItem(slot, stack);
    }

    @Override
    public int func_70297_j_() {
        return ((Container) (Object) this).getMaxStackSize();
    }

    @Override
    public void func_70296_d() {
        ((Container) (Object) this).setChanged();
    }

    @Override
    public boolean func_70300_a(Player player) {
        return ((Container) (Object) this).stillValid(player);
    }

    @Override
    public void func_174889_b(Player player) {
        ((Container) (Object) this).startOpen(player);
    }

    @Override
    public void func_174886_c(Player player) {
        ((Container) (Object) this).stopOpen(player);
    }

    @Override
    public boolean func_94041_b(int slot, ItemStack stack) {
        return ((Container) (Object) this).canPlaceItem(slot, stack);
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
        ((Container) (Object) this).clearContent();
    }
}
