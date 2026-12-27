package dev.universalcraft.shim;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;

import java.util.List;
import java.util.Objects;

/** The game's dye mixing (26.4), which takes colours, not dye items. */
final class T20Dyes {
    private T20Dyes() {
    }

    static ItemStack apply(ItemStack stack, List<DyeItem> dyes) {
        return DyedItemColor.applyDyes(stack, dyes.stream()
                .map(dye -> dye.getDefaultInstance().get(DataComponents.DYE)).filter(Objects::nonNull).toList());
    }
}
