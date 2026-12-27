package dev.universalcraft.shim;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import net.minecraft.core.NonNullList;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * ShapedRecipe's static JSON helpers as Forge 1.20.1 had them, for mods' own serializers that read shaped recipes in
 * the old format (tinkers14.rules), and the old protected field result. The grid is at most 3 by 3, Forge's default.
 */
public final class T14ShapedJson {
    private T14ShapedJson() { }

    private static final int MAX_WIDTH = 3, MAX_HEIGHT = 3;

    /** ShapedRecipe.keyFromJson: one-character keys to ingredients read as Forge read them, and " " to the empty one. */
    public static Map<String, Ingredient> keyFromJson(JsonObject json) {
        Map<String, Ingredient> map = new HashMap<>();
        for (Map.Entry<String, JsonElement> e : json.entrySet()) {
            if (e.getKey().length() != 1) {
                throw new JsonSyntaxException("Bad key " + e.getKey() + ": a key is a single character");
            }
            if (" ".equals(e.getKey())) throw new JsonSyntaxException("Bad key: the space stands for an empty slot");
            map.put(e.getKey(), IngredientJson.fromJsonMaybeEmpty(e.getValue(), false));
        }
        map.put(" ", OldIngredients.empty());
        return map;
    }

    /** ShapedRecipe.patternFromJson: the rows of the pattern, at least one, all equally wide, none past the grid. */
    public static String[] patternFromJson(JsonArray json) {
        if (json.isEmpty() || json.size() > MAX_HEIGHT) throw badPattern("it has " + json.size() + " rows, of 1 to " + MAX_HEIGHT);
        List<String> rows = new ArrayList<>(json.size());
        for (JsonElement element : json) rows.add(GsonHelper.convertToString(element, "pattern row"));
        int width = rows.get(0).length();
        if (rows.stream().anyMatch(row -> row.length() != width)) throw badPattern("its rows differ in width");
        if (width > MAX_WIDTH) throw badPattern("it has " + width + " columns, of at most " + MAX_WIDTH);
        return rows.toArray(String[]::new);
    }

    private static JsonSyntaxException badPattern(String why) {
        return new JsonSyntaxException("Invalid pattern: " + why);
    }

    /** ShapedRecipe.shrink: the smallest rectangle of the pattern that holds every symbol; nothing for a blank one. */
    public static String[] shrink(String[] rows) {
        BitSet usedRows = new BitSet(), usedColumns = new BitSet();
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < rows[y].length(); x++) {
                if (rows[y].charAt(x) == ' ') continue;
                usedRows.set(y);
                usedColumns.set(x);
            }
        }
        if (usedRows.isEmpty()) return new String[0];
        int left = usedColumns.nextSetBit(0), end = usedColumns.length();
        return Arrays.stream(rows, usedRows.nextSetBit(0), usedRows.length()).map(row -> row.substring(left, end)).toArray(String[]::new);
    }
    /** ShapedRecipe.dissolvePattern: the ingredients row by row; every key must be used and defined. */
    public static NonNullList<Ingredient> dissolvePattern(String[] pattern, Map<String, Ingredient> keys, int width, int height) {
        NonNullList<Ingredient> out = NonNullList.withSize(width * height, OldIngredients.empty());
        Set<String> unused = new HashSet<>(keys.keySet());
        unused.remove(" ");
        for (int i = 0; i < pattern.length; i++) {
            for (int j = 0; j < pattern[i].length(); j++) {
                String s = pattern[i].substring(j, j + 1);
                Ingredient ingredient = keys.get(s);
                if (ingredient == null) throw new JsonSyntaxException("Invalid pattern: nothing is defined for " + s);
                unused.remove(s);
                out.set(j + width * i, ingredient);
            }
        }
        if (!unused.isEmpty()) throw new JsonSyntaxException("Keys that the pattern never uses: " + unused);
        return out;
    }

    /** ShapedRecipe.itemStackFromJson, which Forge made CraftingHelper.getItemStack(json, true, true). */
    public static ItemStack itemStackFromJson(JsonObject json) {
        return net.minecraftforge.common.crafting.CraftingHelper.getItemStack(json, true, true);
    }

    /** Forge's ShapedRecipe.getRecipeWidth / getRecipeHeight (IShapedRecipe): the grid's size. */
    public static int recipeWidth(ShapedRecipe recipe) {
        return recipe instanceof T14ShapedRecipe old ? old.getRecipeWidth() : recipe.getWidth();
    }

    public static int recipeHeight(ShapedRecipe recipe) {
        return recipe instanceof T14ShapedRecipe old ? old.getRecipeHeight() : recipe.getHeight();
    }

    /** CraftingBookCategory.CODEC as 1.20.1 typed it: the enum codec by serialized name (byName works on it). */
    public static net.minecraft.util.StringRepresentable.EnumCodec<net.minecraft.world.item.crafting.CraftingBookCategory> bookCategoryCodec() {
        return BOOK_CATEGORIES;
    }

    private static final net.minecraft.util.StringRepresentable.EnumCodec<net.minecraft.world.item.crafting.CraftingBookCategory> BOOK_CATEGORIES =
            net.minecraft.util.StringRepresentable.fromEnum(net.minecraft.world.item.crafting.CraftingBookCategory::values);

    /** The field ShapedRecipe.result: an old recipe's own; the game's recipes give their result for any input. */
    public static ItemStack result(ShapedRecipe recipe) {
        if (recipe instanceof T14ShapedRecipe old) return T14ShapedRecipe.oldResult(old);
        return RecipeCalls.assemble(recipe, CraftingInput.EMPTY, RecipeBridge.anyAccess());
    }
}
