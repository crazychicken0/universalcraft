package dev.universalcraft.shim;

import com.google.gson.JsonObject;
import java.util.Collection;
import net.minecraft.world.item.ItemStack;

/**
 * Stands in for Ingredient.Value, removed in 1.21.2 with the ingredient lists it made up. The copy for 26.4, where
 * the members keep the names they had in 1.20.1.
 */
public interface OldIngredientValue {
    Collection<ItemStack> getItems();

    JsonObject serialize();

    /** getItems, under one name on every target, for UniversalCraft's own classes. */
    default Collection<ItemStack> universalcraft$items() {
        return getItems();
    }

    /** serialize, under one name on every target. */
    default JsonObject universalcraft$serialize() {
        return serialize();
    }
}
