package dev.universalcraft.shim;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * ShapedRecipe as mods made before 1.20.2 extend it (rule "&lt;1.20.2 extend" in tinkers14.rules), and as the old
 * constructors make it: with an id, the grid's size and its ingredients row by row, the empty ingredient for an empty
 * slot. The game's matches and assemble call the old ones, which mods override; the old ones' own answers are the
 * game's for the same grid, as 1.20.1's were (matching in any position and mirrored, the result copied).
 * The old methods carry their intermediary names. 26.4 has its own copy (fabric-26).
 */
public class T14ShapedRecipe extends ShapedRecipe implements OldCraftingRecipe {
    private final ResourceLocation id;
    private final NonNullList<Ingredient> oldIngredients;
    private final ItemStack oldResult;
    private final int oldWidth, oldHeight;

    public T14ShapedRecipe(ResourceLocation id, String group, CraftingBookCategory category, int width, int height,
                           NonNullList<Ingredient> ingredients, ItemStack result, boolean showNotification) {
        super(group, category, pattern(width, height, ingredients), result, showNotification);
        this.id = id;
        this.oldIngredients = ingredients;
        this.oldResult = result;
        this.oldWidth = width;
        this.oldHeight = height;
    }

    public T14ShapedRecipe(ResourceLocation id, String group, CraftingBookCategory category, int width, int height,
                           NonNullList<Ingredient> ingredients, ItemStack result) {
        this(id, group, category, width, height, ingredients, result, true);
    }

    /** The grid as the game has it: an empty slot is no ingredient. */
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

    // For RecipeBridge, which the 26.4 copy needs (it cannot be an OldRecipe there); here OldRecipe gives the same.

    static NonNullList<Ingredient> ingredientsOf(T14ShapedRecipe r) {
        return r.oldIngredients;
    }

    static ResourceLocation idOf(T14ShapedRecipe r) {
        return r.id;
    }

    static boolean fitsOf(T14ShapedRecipe r, int width, int height) {
        return r.method_8113(width, height);
    }

    // ---- The game's methods, which ask the old ones ----

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return method_17728((CraftingContainer) RecipeBridge.container(input), level);
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return method_17727((CraftingContainer) RecipeBridge.container(input), RecipeBridge.access(registries));
    }

    // ---- The old methods ----

    /** matches(CraftingContainer, Level) */
    public boolean method_17728(CraftingContainer grid, Level level) {
        return super.matches(grid.asCraftInput(), level);
    }

    /** assemble(CraftingContainer, RegistryAccess) */
    public ItemStack method_17727(CraftingContainer grid, RegistryAccess registries) {
        return super.assemble(grid.asCraftInput(), registries);
    }

    /** matches(Container, Level): the bridge, for a crafting grid. */
    @Override
    public boolean method_8115(Container container, Level level) {
        return container instanceof CraftingContainer grid && method_17728(grid, level);
    }

    /** assemble(Container, RegistryAccess): the bridge. */
    @Override
    public ItemStack method_8116(Container container, RegistryAccess registries) {
        return method_17727((CraftingContainer) container, registries);
    }

    /** canCraftInDimensions */
    @Override
    public boolean method_8113(int width, int height) {
        return width >= oldWidth && height >= oldHeight;
    }

    /** getResultItem(RegistryAccess): the result itself, as 1.20.1 gave it. */
    @Override
    public ItemStack method_8110(RegistryAccess registries) {
        return oldResult;
    }

    /** getId */
    @Override
    public ResourceLocation method_8114() {
        return id;
    }

    /** getIngredients, with the empty ingredient in empty slots */
    @Override
    public NonNullList<Ingredient> method_8117() {
        return oldIngredients;
    }

    /** Forge's IShapedRecipe.getRecipeWidth */
    public int getRecipeWidth() {
        return oldWidth;
    }

    /** Forge's IShapedRecipe.getRecipeHeight */
    public int getRecipeHeight() {
        return oldHeight;
    }
}
