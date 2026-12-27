// Parts of this file follow Minecraft Forge (LGPL-2.1-only), Copyright (c) Forge Development LLC and contributors.
// Changed for UniversalCraft; see THIRD-PARTY.md.
package net.minecraftforge.common.brewing;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Forge's brewing recipes. The mods' ones reach the brewing stand through dev.universalcraft.shim.T20Brewing. */
public class BrewingRecipeRegistry {
    private static final List<IBrewingRecipe> recipes = new ArrayList<>(List.of(new VanillaBrewingRecipe()));

    public static boolean addRecipe(Ingredient input, Ingredient ingredient, ItemStack output) {
        return addRecipe(new BrewingRecipe(input, ingredient, output));
    }

    public static boolean addRecipe(IBrewingRecipe recipe) {
        return recipes.add(recipe);
    }

    public static ItemStack getOutput(ItemStack input, ItemStack ingredient) {
        if (input.isEmpty() || input.getCount() != 1 || ingredient.isEmpty()) return ItemStack.EMPTY;
        for (IBrewingRecipe recipe : recipes) {
            ItemStack output = recipe.getOutput(input, ingredient);
            if (!output.isEmpty()) return output;
        }
        return ItemStack.EMPTY;
    }

    public static boolean hasOutput(ItemStack input, ItemStack ingredient) {
        return !getOutput(input, ingredient).isEmpty();
    }

    public static boolean canBrew(NonNullList<ItemStack> inputs, ItemStack ingredient, int[] indexes) {
        if (ingredient.isEmpty()) return false;
        for (int i : indexes) {
            if (hasOutput(inputs.get(i), ingredient)) return true;
        }
        return false;
    }

    public static void brewPotions(NonNullList<ItemStack> inputs, ItemStack ingredient, int[] indexes) {
        for (int i : indexes) {
            ItemStack output = getOutput(inputs.get(i), ingredient);
            if (!output.isEmpty()) inputs.set(i, output);
        }
    }

    public static boolean isValidIngredient(ItemStack stack) {
        if (stack.isEmpty()) return false;
        for (IBrewingRecipe recipe : recipes) {
            if (recipe.isIngredient(stack)) return true;
        }
        return false;
    }

    public static boolean isValidInput(ItemStack stack) {
        if (stack.getCount() != 1) return false;
        for (IBrewingRecipe recipe : recipes) {
            if (recipe.isInput(stack)) return true;
        }
        return false;
    }

    public static List<IBrewingRecipe> getRecipes() {
        return Collections.unmodifiableList(recipes);
    }
}
