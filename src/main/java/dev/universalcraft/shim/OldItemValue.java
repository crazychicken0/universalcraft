package dev.universalcraft.shim;

import com.google.gson.JsonObject;
import java.util.Collection;
import java.util.Collections;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/** Stands in for Ingredient.ItemValue (removed in 1.21.2): one stack, matched by its item. Members under the names mods use. */
public class OldItemValue implements OldIngredientValue {
    private final ItemStack field_9021;

    public OldItemValue(ItemStack item) {
        this.field_9021 = item;
    }

    /** getItems */
    @Override
    public Collection<ItemStack> method_8108() {
        return Collections.singleton(field_9021);
    }

    /** serialize */
    @Override
    public JsonObject method_8109() {
        JsonObject json = new JsonObject();
        json.addProperty("item", BuiltInRegistries.ITEM.getKey(field_9021.getItem()).toString());
        return json;
    }

    /** The stack, for UniversalCraft's own classes. */
    public ItemStack universalcraft$stack() {
        return field_9021;
    }
}
