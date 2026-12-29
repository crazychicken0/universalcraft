package dev.universalcraft.shim;

import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;

/** SimpleCraftingRecipeSerializer.Factory of 1.20.2 to 1.21.1. */
@FunctionalInterface
public interface NeoRecipeFactory<T extends CraftingRecipe> {
    T create(CraftingBookCategory category);
}
