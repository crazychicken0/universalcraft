package dev.universalcraft.shim;

import net.minecraft.world.inventory.RecipeBookType;

/** Start-up calls of Forge mods that 26.4 has no counterpart for (client26start-26.rules). */
public final class Client26Start {
    private Client26Start() { }

    /** Forge's RecipeBookType.create. The enum cannot grow, so the new book is the crafting book. */
    public static RecipeBookType recipeBookType(String name) {
        return RecipeBookType.CRAFTING;
    }
}
