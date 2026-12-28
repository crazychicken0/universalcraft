package dev.universalcraft.shim;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/**
 * Recipe as it was before 1.20.2, for mod classes that implemented it directly (rule "implement" in tinkers3.rules).
 * The old methods are declared under their intermediary names, which the mod's methods have; the game's new ones
 * call them.
 *
 * <p>What the game no longer asks of a recipe: its id (the recipe's holder has the id the recipe was read under, the
 * same one {@link OldRecipeSerializer} passes to fromJson), its result and ingredients and the grid it fits (the
 * recipe book now uses {@link #display()}, which stays empty, so the recipe book and toasts show nothing for these
 * recipes), and its toast symbol.
 */
public interface OldRecipe<I extends RecipeInput> extends Recipe<I> {
    /** matches(Container, Level) */
    boolean method_8115(Container container, Level level);

    /** assemble(Container, RegistryAccess) */
    ItemStack method_8116(Container container, RegistryAccess registries);

    /** canCraftInDimensions(int, int) */
    boolean method_8113(int width, int height);

    /** getResultItem(RegistryAccess) */
    ItemStack method_8110(RegistryAccess registries);

    /** getId() */
    ResourceLocation method_8114();

    /** getRemainingItems(Container), as 1.20.1 had it. */
    default NonNullList<ItemStack> method_8111(Container container) {
        NonNullList<ItemStack> out = NonNullList.withSize(container.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < out.size(); i++) out.set(i, container.getItem(i).getItem().getCraftingRemainder());
        return out;
    }

    /** getIngredients(), as 1.20.1 had it. */
    default NonNullList<Ingredient> method_8117() {
        return NonNullList.create();
    }

    /** getToastSymbol(), as 1.20.1 had it. */
    default ItemStack method_17447() {
        return new ItemStack(Blocks.CRAFTING_TABLE);
    }

    @Override
    default boolean matches(I input, Level level) {
        return method_8115(RecipeBridge.container(input), level);
    }

    @Override
    default ItemStack assemble(I input, HolderLookup.Provider registries) {
        return method_8116(RecipeBridge.container(input), RecipeBridge.access(registries));
    }

    /**
     * From the old ingredient list, so that a machine can give the recipe to the player (a special recipe cannot be
     * unlocked) and the machine's recipe book can place it. {@link #display()} stays empty, so the game's own books
     * never show it. A list the game cannot place (none, or one with empty places) leaves the recipe special.
     */
    @Override
    default PlacementInfo placementInfo() {
        NonNullList<Ingredient> ingredients = method_8117();
        if (ingredients.isEmpty() || ingredients.stream().anyMatch(i -> i == null || i.isEmpty())) return PlacementInfo.NOT_PLACEABLE;
        return PlacementInfo.create(ingredients);
    }

    /** Only read together with {@link #display()}, which is empty. */
    @Override
    default RecipeBookCategory recipeBookCategory() {
        return RecipeBookCategories.CRAFTING_MISC;
    }

    /**
     * As 1.20.1 had it, a recipe is not special unless it says so; but the game drops a recipe that the recipe book
     * cannot place and that is not special, so such a recipe says it is.
     */
    @Override
    default boolean isSpecial() {
        return placementInfo().isImpossibleToPlace();
    }

    // Calls to the old methods for code that cannot name them, such as the port to targets with other names.

    static boolean oldMatches(OldRecipe<?> r, Container container, Level level) { return r.method_8115(container, level); }

    static ItemStack oldAssemble(OldRecipe<?> r, Container container, RegistryAccess registries) { return r.method_8116(container, registries); }

    static boolean oldFits(OldRecipe<?> r, int width, int height) { return r.method_8113(width, height); }

    static ItemStack oldResult(OldRecipe<?> r, RegistryAccess registries) { return r.method_8110(registries); }

    static ResourceLocation oldId(OldRecipe<?> r) { return r.method_8114(); }

    static NonNullList<ItemStack> oldRemaining(OldRecipe<?> r, Container container) { return r.method_8111(container); }

    static NonNullList<Ingredient> oldIngredients(OldRecipe<?> r) { return r.method_8117(); }
}
