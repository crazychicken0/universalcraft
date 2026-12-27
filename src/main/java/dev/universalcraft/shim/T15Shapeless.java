package dev.universalcraft.shim;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.minecraft.core.NonNullList;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapelessRecipe;

/**
 * tinkers15: what ShapelessRecipe.Serializer did in 1.20.1, for mods that ask the game's shapeless serializer
 * (RecipeSerializer.SHAPELESS_RECIPE) to read their recipes (Tinkers' shapeless material recipes): 1.20.1's JSON and
 * network form, giving a {@link T15ShapelessRecipe} that keeps the id it was read under. Also the old protected field
 * result (tinkers15.rules). Both targets use this class.
 */
public final class T15Shapeless {
    private T15Shapeless() { }

    private static final int MAX = 9; // 3 by 3, Forge's default grid

    /** ShapelessRecipe.Serializer.fromJson of 1.20.1. */
    public static ShapelessRecipe read(ResourceLocation id, JsonObject json) {
        String group = GsonHelper.getAsString(json, "group", "");
        CraftingBookCategory category = category(GsonHelper.getAsString(json, "category", null));
        NonNullList<Ingredient> ingredients = NonNullList.create();
        for (JsonElement e : GsonHelper.getAsJsonArray(json, "ingredients")) {
            Ingredient i = IngredientJson.fromJsonMaybeEmpty(e, false);
            if (i != OldIngredients.empty()) ingredients.add(i); // 1.20.1 skipped empty ingredients
        }
        if (ingredients.isEmpty()) throw new JsonParseException("No ingredients for shapeless recipe");
        if (ingredients.size() > MAX) throw new JsonParseException("Too many ingredients for shapeless recipe. The maximum is " + MAX);
        ItemStack result = T14ShapedJson.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result"));
        return new T15ShapelessRecipe(id, group, category, result, ingredients);
    }

    private static CraftingBookCategory category(String name) {
        if (name != null) for (CraftingBookCategory c : CraftingBookCategory.values()) if (c.getSerializedName().equals(name)) return c;
        return CraftingBookCategory.MISC;
    }

    /** ShapelessRecipe.Serializer.fromNetwork of 1.20.1: group, category, ingredients, result. */
    public static ShapelessRecipe readNet(ResourceLocation id, FriendlyByteBuf buf) {
        String group = buf.readUtf();
        CraftingBookCategory category = buf.readEnum(CraftingBookCategory.class);
        int n = buf.readVarInt();
        NonNullList<Ingredient> ingredients = NonNullList.create();
        for (int i = 0; i < n; i++) ingredients.add(IngredientJson.fromNetwork(buf));
        return new T15ShapelessRecipe(id, group, category, WorldStacks.readItem(buf), ingredients);
    }

    /** ShapelessRecipe.Serializer.toNetwork of 1.20.1. */
    public static void writeNet(FriendlyByteBuf buf, ShapelessRecipe recipe) {
        NonNullList<Ingredient> ingredients = RecipeBridge.ingredients(recipe);
        buf.writeUtf(recipe.group());
        buf.writeEnum(recipe.category());
        buf.writeVarInt(ingredients.size());
        for (Ingredient i : ingredients) IngredientJson.toNetwork(i, buf);
        WorldStacks.writeItem(buf, result(recipe));
    }

    /** The field ShapelessRecipe.result: an old recipe's own; the game's recipes give their result for any input. */
    public static ItemStack result(ShapelessRecipe recipe) {
        if (recipe instanceof T15ShapelessRecipe old) return T15ShapelessRecipe.oldResult(old);
        return RecipeCalls.assemble(recipe, CraftingInput.EMPTY, RecipeBridge.anyAccess());
    }
}
