package net.minecraftforge.common.brewing;

import net.minecraft.world.item.ItemStack;

public interface IBrewingRecipe {
    boolean isInput(ItemStack input);

    boolean isIngredient(ItemStack ingredient);

    /** The result of brewing, or an empty stack when this recipe does not apply. */
    ItemStack getOutput(ItemStack input, ItemStack ingredient);
}
