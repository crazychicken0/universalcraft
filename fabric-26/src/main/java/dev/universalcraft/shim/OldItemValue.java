package dev.universalcraft.shim;

import com.google.gson.JsonObject;
import java.util.Collection;
import java.util.Collections;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/** Stands in for Ingredient.ItemValue (removed in 1.21.2): one stack, matched by its item. The copy for 26.4, with the names of 1.20.1. */
public class OldItemValue implements OldIngredientValue {
    private final ItemStack item;

    public OldItemValue(ItemStack item) {
        this.item = item;
    }

    @Override
    public Collection<ItemStack> getItems() {
        return Collections.singleton(item);
    }

    @Override
    public JsonObject serialize() {
        JsonObject json = new JsonObject();
        json.addProperty("item", BuiltInRegistries.ITEM.getKey(item.getItem()).toString());
        return json;
    }

    /** The stack, for UniversalCraft's own classes. */
    public ItemStack universalcraft$stack() {
        return item;
    }
}
