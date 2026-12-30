package dev.universalcraft.shim;

import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.PlacementInfo;

/** Defaults added to Recipe after 1.21.1, for old NeoForge classes implementing CraftingRecipe directly. */
public interface NeoCraftingRecipe extends CraftingRecipe {
    @Override
    default boolean showNotification() {
        return true;
    }

    @Override
    default PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }
}
