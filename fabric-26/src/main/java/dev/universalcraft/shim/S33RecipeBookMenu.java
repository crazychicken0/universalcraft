package dev.universalcraft.shim;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.slf4j.LoggerFactory;

/**
 * RecipeBookMenu of before 1.21.2 ("extend" rule in screens33-26.rules). Placing a recipe from the book is asked of the
 * menu since; the old menus did not do that themselves, so nothing is moved, and that is logged once.
 */
public abstract class S33RecipeBookMenu extends RecipeBookMenu {
    private static boolean said;

    public S33RecipeBookMenu(MenuType<?> type, int id) {
        super(type, id);
    }

    @Override
    public PostPlaceAction handlePlacement(boolean all, boolean creative, RecipeHolder<?> recipe, ServerLevel level, Inventory inventory) {
        if (!said) {
            said = true;
            LoggerFactory.getLogger("UniversalCraft").warn("UniversalCraft: {} cannot place a recipe from the recipe book",
                    getClass().getName());
        }
        return PostPlaceAction.NOTHING;
    }
}