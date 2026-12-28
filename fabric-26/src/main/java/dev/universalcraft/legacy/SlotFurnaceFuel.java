package dev.universalcraft.legacy;

import net.minecraft.world.item.ItemStack;

public class SlotFurnaceFuel extends Slot {
    public SlotFurnaceFuel(IInventory inventory, int index, int x, int y) {
        super(inventory, index, x, y);
    }

    public static boolean func_178173_c_(ItemStack stack) {
        return stack.getItem() == net.minecraft.world.item.Items.BUCKET;
    }
}
