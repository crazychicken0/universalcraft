package dev.universalcraft.shim;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeBookCategory;

/**
 * CraftingRecipe as it was before 1.20.2, for mod classes and interfaces that implemented it directly (rule "implement"
 * in tinkers3.rules). See {@link OldRecipe}; the crafting grid now also asks for the items left behind.
 */
public interface OldCraftingRecipe extends OldRecipe<CraftingInput>, CraftingRecipe {
    @Override
    default NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        return OldRecipe.oldRemaining(this, RecipeBridge.container(input));
    }

    @Override
    default RecipeBookCategory recipeBookCategory() {
        return CraftingRecipe.super.recipeBookCategory();
    }
}