package dev.universalcraft.shim;

import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;

import java.util.List;

/** The game's dye mixing (1.21.10). fabric-26 has its own class of this name. */
final class T20Dyes {
    private T20Dyes() {
    }

    static ItemStack apply(ItemStack stack, List<DyeItem> dyes) {
        return DyedItemColor.applyDyes(stack, dyes);
    }
}
