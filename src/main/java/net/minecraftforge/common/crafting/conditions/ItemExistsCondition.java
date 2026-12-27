package net.minecraftforge.common.crafting.conditions;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraftforge.common.crafting.CraftingHelper;
public class ItemExistsCondition implements ICondition {
    private static final ResourceLocation NAME = ResourceLocation.fromNamespaceAndPath("forge", "item_exists");
    private final ResourceLocation item;

    public ItemExistsCondition(String location) {
        this(ResourceLocation.parse(location));
    }

    public ItemExistsCondition(String namespace, String path) {
        this(ResourceLocation.fromNamespaceAndPath(namespace, path));
    }

    public ItemExistsCondition(ResourceLocation item) {
        this.item = item;
    }

    @Override public ResourceLocation getID() { return NAME; }
    @Override public boolean test(IContext context) { return net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(item); }
    @Override public String toString() { return "item_exists(\"" + item + "\")"; }

    public static class Serializer implements IConditionSerializer<ItemExistsCondition> {
        public static final Serializer INSTANCE = new Serializer();
        @Override public void write(JsonObject json, ItemExistsCondition value) { json.addProperty("item", value.item.toString()); }
        @Override public ItemExistsCondition read(JsonObject json) { return new ItemExistsCondition(GsonHelper.getAsString(json, "item")); }
        @Override public ResourceLocation getID() { return NAME; }
    }
}
