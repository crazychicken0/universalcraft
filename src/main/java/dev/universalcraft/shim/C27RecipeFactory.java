package dev.universalcraft.shim;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;

/** SimpleCraftingRecipeSerializer.Factory of 1.20.1. */
@FunctionalInterface
public interface C27RecipeFactory<T extends CraftingRecipe> {
    T create(ResourceLocation id, CraftingBookCategory category);
}