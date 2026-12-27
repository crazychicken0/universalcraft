package dev.universalcraft.shim;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** screens33: item.isValidRepairItem of 1.20.1, called on any item. */
public final class S33Items {
    private S33Items() { }

    public static boolean validRepair(Item item, ItemStack stack, ItemStack repair) {
        return ((S33ItemAnswers) item).universalcraft$isValidRepairItem(stack, repair);
    }
}