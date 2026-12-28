package dev.universalcraft.legacy;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public interface IInventory {
    int func_70302_i_();

    boolean func_191420_l();

    ItemStack func_70301_a(int slot);

    ItemStack func_70298_a(int slot, int count);

    ItemStack func_70304_b(int slot);

    void func_70299_a(int slot, ItemStack stack);

    int func_70297_j_();

    void func_70296_d();

    boolean func_70300_a(Player player);

    void func_174889_b(Player player);

    void func_174886_c(Player player);

    boolean func_94041_b(int slot, ItemStack stack);

    int func_174887_a_(int id);

    void func_174885_b(int id, int value);

    int func_174890_g();

    void func_174888_l();

    default String func_70005_c_() {
        return "";
    }

    default boolean func_145818_k_() {
        return false;
    }

    default Component func_145748_c_() {
        return Component.translatable(func_70005_c_());
    }
}
