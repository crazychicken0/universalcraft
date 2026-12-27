package dev.universalcraft.shim;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import net.minecraft.core.NonNullList;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;

import java.util.Map;

/**
 * tinkers15: what ShapedRecipe.Serializer did in 1.20.1, for mods that ask the game's shaped serializer
 * (RecipeSerializer.SHAPED_RECIPE) to read their recipes, or extend it: the JSON of 1.20.1 (pattern, key, result with
 * "item"/"count"/"nbt", group, category, show_notification) and its network form, giving a {@link T14ShapedRecipe}
 * that keeps the id it was read under, as 1.20.1's recipe did. Both targets use this class.
 */
public final class T15ShapedFormat {
    private T15ShapedFormat() { }

    /** ShapedRecipe.Serializer.fromJson of 1.20.1. */
    public static ShapedRecipe read(ResourceLocation id, JsonObject json) {
        String group = GsonHelper.getAsString(json, "group", "");
        CraftingBookCategory category = category(GsonHelper.getAsString(json, "category", null));
        Map<String, Ingredient> key = T14ShapedJson.keyFromJson(GsonHelper.getAsJsonObject(json, "key"));
        String[] pattern = T14ShapedJson.shrink(T14ShapedJson.patternFromJson(GsonHelper.getAsJsonArray(json, "pattern")));
        if (pattern.length == 0) throw new JsonSyntaxException("Invalid pattern: empty pattern not allowed");
        int width = pattern[0].length(), height = pattern.length;
        NonNullList<Ingredient> ingredients = T14ShapedJson.dissolvePattern(pattern, key, width, height);
        ItemStack result = T14ShapedJson.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result"));
        boolean notify = GsonHelper.getAsBoolean(json, "show_notification", true);
        return new T14ShapedRecipe(id, group, category, width, height, ingredients, result, notify);
    }

    /** CraftingBookCategory.CODEC.byName(name, MISC): an unknown or missing name is MISC. */
    private static CraftingBookCategory category(String name) {
        if (name != null) for (CraftingBookCategory c : CraftingBookCategory.values()) if (c.getSerializedName().equals(name)) return c;
        return CraftingBookCategory.MISC;
    }

    /** ShapedRecipe.Serializer.fromNetwork of 1.20.1: width, height, group, category, ingredients, result, notification. */
    public static ShapedRecipe readNet(ResourceLocation id, FriendlyByteBuf buf) {
        int width = buf.readVarInt(), height = buf.readVarInt();
        String group = buf.readUtf();
        CraftingBookCategory category = buf.readEnum(CraftingBookCategory.class);
        NonNullList<Ingredient> ingredients = NonNullList.withSize(width * height, OldIngredients.empty());
        for (int i = 0; i < ingredients.size(); i++) ingredients.set(i, buf.readBoolean() ? IngredientJson.fromNetwork(buf) : OldIngredients.empty());
        ItemStack result = WorldStacks.readItem(buf);
        boolean notify = buf.readBoolean();
        return new T14ShapedRecipe(id, group, category, width, height, ingredients, result, notify);
    }

    /**
     * ShapedRecipe.Serializer.toNetwork of 1.20.1. Since 1.21.2 an ingredient cannot be empty, so each one is preceded
     * by whether it is there; {@link #readNet} reads the same.
     */
    public static void writeNet(FriendlyByteBuf buf, ShapedRecipe recipe) {
        int width = T14ShapedJson.recipeWidth(recipe), height = T14ShapedJson.recipeHeight(recipe);
        NonNullList<Ingredient> ingredients = RecipeBridge.ingredients(recipe);
        buf.writeVarInt(width);
        buf.writeVarInt(height);
        buf.writeUtf(recipe.group());
        buf.writeEnum(recipe.category());
        for (Ingredient i : ingredients) {
            boolean present = i != OldIngredients.empty();
            buf.writeBoolean(present);
            if (present) IngredientJson.toNetwork(i, buf);
        }
        WorldStacks.writeItem(buf, T14ShapedJson.result(recipe));
        buf.writeBoolean(recipe.showNotification());
    }
}
