package dev.universalcraft.shim;

import com.google.gson.JsonObject;
import java.util.Collection;
import net.minecraft.world.item.ItemStack;

/**
 * Stands in for Ingredient.Value, removed in 1.21.2 with the ingredient lists it made up: one entry of an ingredient,
 * the stacks it lists and its JSON form. The members have the names mods use (getItems, serialize).
 */
public interface OldIngredientValue {
    /** getItems */
    Collection<ItemStack> method_8108();

    /** serialize */
    JsonObject method_8109();

    /** getItems, under one name on every target, for UniversalCraft's own classes. */
    default Collection<ItemStack> universalcraft$items() {
        return method_8108();
    }

    /** serialize, under one name on every target. */
    default JsonObject universalcraft$serialize() {
        return method_8109();
    }
}
