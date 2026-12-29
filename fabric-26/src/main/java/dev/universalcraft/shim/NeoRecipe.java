package dev.universalcraft.shim;

import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeInput;

/**
 * What a 1.21.1 NeoForge mod's recipe implements instead of Recipe: what every recipe had by default there, or did not
 * have to say, the game now asks of each one.
 */
public interface NeoRecipe<T extends RecipeInput> extends Recipe<T> {
    default String getGroup() {
        return "";
    }

    @Override
    default String group() {
        return getGroup();
    }

    @Override
    default boolean showNotification() {
        return true;
    }

    /** Not shown as placeable in the recipe book. */
    @Override
    default PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    default RecipeBookCategory recipeBookCategory() {
        return RecipeBookCategories.CRAFTING_MISC;
    }
}
