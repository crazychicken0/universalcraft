package dev.universalcraft.legacy;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class ContainerChest extends Container {
    private final IInventory chest;
    private final int rows;

    public ContainerChest(IInventory player, IInventory chest, Player who) {
        this.chest = chest;
        this.rows = chest.func_70302_i_() / 9;
        chest.func_174889_b(who);
        int down = (rows - 4) * 18;
        for (int row = 0; row < rows; row++)
            for (int col = 0; col < 9; col++) func_75146_a(new Slot(chest, col + row * 9, 8 + col * 18, 18 + row * 18));
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++) func_75146_a(new Slot(player, col + row * 9 + 9, 8 + col * 18, 103 + row * 18 + down));
        for (int col = 0; col < 9; col++) func_75146_a(new Slot(player, col, 8 + col * 18, 161 + down));
    }

    @Override
    public boolean func_75145_c(Player player) {
        return chest.func_70300_a(player);
    }

    @Override
    public ItemStack func_82846_b(Player player, int index) {
        ItemStack before = ItemStack.EMPTY;
        Slot slot = func_75139_a(index);
        if (slot.func_75216_d()) {
            ItemStack stack = slot.func_75211_c();
            before = stack.copy();
            boolean moved = index < rows * 9 ? func_75135_a(stack, rows * 9, field_75151_b.size(), true) : func_75135_a(stack, 0, rows * 9, false);
            if (!moved) return ItemStack.EMPTY;
            if (stack.isEmpty()) slot.func_75215_d(ItemStack.EMPTY);
            else slot.func_75218_e();
        }
        return before;
    }

    @Override
    public void func_75134_a(Player player) {
        chest.func_174886_c(player);
    }

    public IInventory func_85151_d() {
        return chest;
    }
}
