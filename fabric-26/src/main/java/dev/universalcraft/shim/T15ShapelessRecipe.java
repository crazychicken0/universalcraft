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
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;

/**
 * tinkers15: ShapelessRecipe as mods made before 1.20.2 extend it, for 26.4 (see the 1.21.10 copy): the game's recipe
 * takes its flags and book data as records and its result as a template, and assemble takes no registries. The old
 * methods keep the names they had in 1.20.1. 26.4's ShapelessRecipe has no getIngredients of its own, so this one is
 * an {@link OldRecipe} (unlike T14ShapedRecipe) and RecipeBridge asks it as it asks any old recipe.
 */
public class T15ShapelessRecipe extends ShapelessRecipe implements OldRecipe<CraftingInput> {
    private final Identifier id;
    private final NonNullList<Ingredient> oldIngredients;
    private final ItemStack oldResult;

    public T15ShapelessRecipe(Identifier id, String group, CraftingBookCategory category, ItemStack result, NonNullList<Ingredient> ingredients) {
        super(new Recipe.CommonInfo(true), new CraftingRecipe.CraftingBookInfo(category, group), ItemStackTemplate.fromNonEmptyStack(result), ingredients);
        this.id = id;
        this.oldIngredients = ingredients;
        this.oldResult = result;
    }

    static ItemStack oldResult(T15ShapelessRecipe r) {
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

    @Override
    public boolean matches(Container container, Level level) {
        return container instanceof CraftingContainer grid && matches(grid, level);
    }

    @Override
    public ItemStack assemble(Container container, RegistryAccess registries) {
        return assemble((CraftingContainer) container, registries);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= oldIngredients.size();
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        return oldResult;
    }

    @Override
    public Identifier getId() {
        return id;
    }

    /** The game's shapeless recipe's own answer, not OldRecipe's. */
    @Override
    public net.minecraft.world.item.crafting.RecipeBookCategory recipeBookCategory() {
        return super.recipeBookCategory();
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return oldIngredients;
    }
}
