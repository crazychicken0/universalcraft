package net.minecraftforge.common.crafting;

import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;

/**
 * tinkers15: Forge's interface of shaped recipes, the grid's size. Forge made the game's ShapedRecipe implement it;
 * here dev.universalcraft.world.mixin15.T15ShapedRecipeMixin does (old ShapedRecipe subclasses answer with their own
 * size, T14ShapedRecipe).
 */
public interface IShapedRecipe<T extends RecipeInput> extends Recipe<T> {
    int getRecipeWidth();

    int getRecipeHeight();
}
