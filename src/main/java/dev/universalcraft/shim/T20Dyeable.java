package dev.universalcraft.shim;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;

import java.util.List;

/** 1.20.1's DyeableLeatherItem (class_1768); the colour is the dyed_color component. Members have intermediary names. */
public interface T20Dyeable {
    // 26.4 names these as Mojang did
    default boolean hasCustomColor(ItemStack stack) {
        return method_7801(stack);
    }

    default int getColor(ItemStack stack) {
        return method_7800(stack);
    }

    default void clearColor(ItemStack stack) {
        method_7798(stack);
    }

    default void setColor(ItemStack stack, int color) {
        method_7799(stack, color);
    }

    static ItemStack dyeArmor(ItemStack stack, List<DyeItem> dyes) {
        return method_19261(stack, dyes);
    }

    /** hasCustomColor */
    default boolean method_7801(ItemStack stack) {
        return stack.has(DataComponents.DYED_COLOR);
    }

    /** getColor */
    default int method_7800(ItemStack stack) {
        DyedItemColor color = stack.get(DataComponents.DYED_COLOR);
        return color != null ? color.rgb() : 0xA06540;
    }

    /** clearColor */
    default void method_7798(ItemStack stack) {
        stack.remove(DataComponents.DYED_COLOR);
    }

    /** setColor */
    default void method_7799(ItemStack stack, int color) {
        stack.set(DataComponents.DYED_COLOR, new DyedItemColor(color));
    }

    /** dyeArmor: a new stack with the dyes mixed into the old colour, or empty if the item cannot be dyed. */
    static ItemStack method_19261(ItemStack stack, List<DyeItem> dyes) {
        return T20Misc.isDyeable(stack.getItem()) ? T20Dyes.apply(stack, dyes) : ItemStack.EMPTY;
    }
}
