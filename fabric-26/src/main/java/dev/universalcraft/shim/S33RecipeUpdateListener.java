package dev.universalcraft.shim;

import net.minecraft.client.gui.screens.recipebook.RecipeUpdateListener;
import net.minecraft.world.item.crafting.display.RecipeDisplay;

/** RecipeUpdateListener of before 1.21.2: screens had no ghost recipe of the server to show ("implement" rule). */
public interface S33RecipeUpdateListener extends RecipeUpdateListener {
    S33RecipeBook getRecipeBookComponent();

    /** The server sends this only after placing a recipe from the book, which these screens' menus do not do. */
    @Override
    default void fillGhostRecipe(RecipeDisplay display) {
    }
}