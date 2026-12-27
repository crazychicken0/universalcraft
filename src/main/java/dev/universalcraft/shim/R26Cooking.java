package dev.universalcraft.shim;

import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.crafting.SmokingRecipe;

/**
 * recipes26: the cooking recipes as mods made before 1.20.2 make and extend them (Mantle's *ResultRecipe and
 * CookingRecipeBuilder). {@code new SmeltingRecipe(id, group, category, ingredient, result, experience, time)} makes
 * the old-style recipe ({@link R26SmeltingRecipe} and its siblings, rules in recipes26.rules), and the protected field
 * {@code ingredient} is the recipe's input. 26.4 has its own copy.
 */
public final class R26Cooking {
    private R26Cooking() { }

    public static SmeltingRecipe smelting(ResourceLocation id, String group, CookingBookCategory category, Ingredient ingredient, ItemStack result, float experience, int time) {
        return new R26SmeltingRecipe(id, group, category, ingredient, result, experience, time);
    }

    public static BlastingRecipe blasting(ResourceLocation id, String group, CookingBookCategory category, Ingredient ingredient, ItemStack result, float experience, int time) {
        return new R26BlastingRecipe(id, group, category, ingredient, result, experience, time);
    }

    public static SmokingRecipe smoking(ResourceLocation id, String group, CookingBookCategory category, Ingredient ingredient, ItemStack result, float experience, int time) {
        return new R26SmokingRecipe(id, group, category, ingredient, result, experience, time);
    }

    public static CampfireCookingRecipe campfire(ResourceLocation id, String group, CookingBookCategory category, Ingredient ingredient, ItemStack result, float experience, int time) {
        return new R26CampfireRecipe(id, group, category, ingredient, result, experience, time);
    }

    /** AbstractCookingRecipe.ingredient (protected in 1.20.1): the input. */
    public static Ingredient ingredient(AbstractCookingRecipe recipe) {
        return recipe.input();
    }

    /** 1.20.1's AbstractCookingRecipe.matches(Container, Level): the input accepts the first slot. */
    static boolean firstSlotMatches(AbstractCookingRecipe recipe, Container container) {
        return recipe.input().test(container.getItem(0));
    }

    /** 1.20.1's getIngredients: the input alone. */
    static NonNullList<Ingredient> inputList(AbstractCookingRecipe recipe) {
        NonNullList<Ingredient> out = NonNullList.create();
        out.add(recipe.input());
        return out;
    }
}
