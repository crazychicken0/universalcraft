package dev.universalcraft.shim;

import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * ShapedRecipe as mods made before 1.20.2 extend it, for 26.4 (see the 1.21.10 copy): here the game's recipe takes
 * its notification flag, book category and group as records and its result as a template, and assemble takes no
 * registries. The old methods keep the names they had in 1.20.1. It is not an OldRecipe here: that interface's old getIngredients()
 * clashes in Java with the game's, so RecipeBridge asks this class itself (idOf, ingredientsOf, fitsOf, oldResult).
 */
public class T14ShapedRecipe extends ShapedRecipe {
    private final Identifier id;
    private final NonNullList<Ingredient> oldIngredients;
    private final ItemStack oldResult;
    private final int oldWidth, oldHeight;

    public T14ShapedRecipe(Identifier id, String group, CraftingBookCategory category, int width, int height,
                           NonNullList<Ingredient> ingredients, ItemStack result, boolean showNotification) {
        super(new Recipe.CommonInfo(showNotification), new CraftingRecipe.CraftingBookInfo(category, group),
                pattern(width, height, ingredients), ItemStackTemplate.fromNonEmptyStack(result));
        this.id = id;
        this.oldIngredients = ingredients;
        this.oldResult = result;
        this.oldWidth = width;
        this.oldHeight = height;
    }

    public T14ShapedRecipe(Identifier id, String group, CraftingBookCategory category, int width, int height,
                           NonNullList<Ingredient> ingredients, ItemStack result) {
        this(id, group, category, width, height, ingredients, result, true);
    }

    static ShapedRecipePattern pattern(int width, int height, NonNullList<Ingredient> ingredients) {
        if (ingredients.size() != width * height) {
            throw new IllegalArgumentException("a shaped recipe of " + width + " by " + height + " was given " + ingredients.size() + " ingredients");
        }
        List<Optional<Ingredient>> slots = new ArrayList<>(ingredients.size());
        for (Ingredient i : ingredients) slots.add(i == OldIngredients.empty() ? Optional.empty() : Optional.of(i));
        return new ShapedRecipePattern(width, height, slots, Optional.empty());
    }

    static ItemStack oldResult(T14ShapedRecipe r) {
        return r.oldResult;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return matches((CraftingContainer) RecipeBridge.container(input), level);
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        return assemble((CraftingContainer) RecipeBridge.container(input), RecipeBridge.anyAccess());
    }

    public boolean matches(CraftingContainer grid, Level level) {
        return super.matches(grid.asCraftInput(), level);
    }

    public ItemStack assemble(CraftingContainer grid, RegistryAccess registries) {
        return super.assemble(grid.asCraftInput());
    }

    public boolean matches(Container container, Level level) {
        return container instanceof CraftingContainer grid && matches(grid, level);
    }

    public ItemStack assemble(Container container, RegistryAccess registries) {
        return assemble((CraftingContainer) container, registries);
    }

    public boolean canCraftInDimensions(int width, int height) {
        return width >= oldWidth && height >= oldHeight;
    }

    public ItemStack getResultItem(RegistryAccess registries) {
        return oldResult;
    }

    public Identifier getId() {
        return id;
    }

    // getIngredients()NonNullList cannot be declared next to the game's getIngredients()List in Java; calls to it
    // reach RecipeBridge.ingredients, which asks ingredientsOf.

    static NonNullList<Ingredient> ingredientsOf(T14ShapedRecipe r) {
        return r.oldIngredients;
    }

    static Identifier idOf(T14ShapedRecipe r) {
        return r.id;
    }

    static boolean fitsOf(T14ShapedRecipe r, int width, int height) {
        return r.canCraftInDimensions(width, height);
    }

    public int getRecipeWidth() {
        return oldWidth;
    }

    public int getRecipeHeight() {
        return oldHeight;
    }
}
