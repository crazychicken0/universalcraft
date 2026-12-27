package dev.universalcraft.shim;

import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.Identifier;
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
 * The copy for 26.4, where the old methods keep the names they had in 1.20.1. The game's new methods call them.
 *
 * <p>What the game no longer asks of a recipe: its id (the recipe's holder has the id the recipe was read under, the
 * same one the old serializer was given), its result and ingredients and the grid it fits (the
 * recipe book now uses {@link #display()}, which stays empty, so the recipe book and toasts show nothing for these
 * recipes), and its toast symbol.
 */
public interface OldRecipe<I extends RecipeInput> extends Recipe<I> {
    boolean matches(Container container, Level level);

    ItemStack assemble(Container container, RegistryAccess registries);

    boolean canCraftInDimensions(int width, int height);

    ItemStack getResultItem(RegistryAccess registries);

    Identifier getId();

    /** As 1.20.1 had it. */
    default NonNullList<ItemStack> getRemainingItems(Container container) {
        NonNullList<ItemStack> out = NonNullList.withSize(container.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < out.size(); i++) out.set(i, remainder(container.getItem(i)));
        return out;
    }

    /** As 1.20.1 had it. */
    default NonNullList<Ingredient> getIngredients() {
        return NonNullList.create();
    }

    /** As 1.20.1 had it. */
    default ItemStack getToastSymbol() {
        return new ItemStack(Blocks.CRAFTING_TABLE);
    }

    @Override
    default boolean matches(I input, Level level) {
        return matches(RecipeBridge.container(input), level);
    }

    @Override
    default ItemStack assemble(I input) {
        return assemble(RecipeBridge.container(input), WorldRegistries.current());
    }

    /** As 1.20.1 had it; 26.4 made it abstract. */
    @Override
    default String group() {
        return "";
    }

    /** As 1.20.1 had it; 26.4 made it abstract. */
    @Override
    default boolean showNotification() {
        return true;
    }

    private static ItemStack remainder(ItemStack stack) {
        net.minecraft.world.item.ItemStackTemplate t = stack.getItem().getCraftingRemainder();
        return t == null ? ItemStack.EMPTY : t.create();
    }

    /** Nothing can be placed by the recipe book; it is never shown there (see above). */
    @Override
    default PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    /** Only read together with {@link #display()}, which is empty. */
    @Override
    default RecipeBookCategory recipeBookCategory() {
        return RecipeBookCategories.CRAFTING_MISC;
    }

    /**
     * As 1.20.1 had it, a recipe is not special unless it says so; but the game drops a recipe that the recipe book
     * cannot place and that is not special, so such a recipe says it is (the recipe book would not show it anyway).
     */
    @Override
    default boolean isSpecial() {
        return placementInfo().isImpossibleToPlace();
    }

    // Calls to the old methods for code that cannot name them, such as the port to targets with other names.

    static boolean oldMatches(OldRecipe<?> r, Container container, Level level) { return r.matches(container, level); }

    static ItemStack oldAssemble(OldRecipe<?> r, Container container, RegistryAccess registries) { return r.assemble(container, registries); }

    static boolean oldFits(OldRecipe<?> r, int width, int height) { return r.canCraftInDimensions(width, height); }

    static ItemStack oldResult(OldRecipe<?> r, RegistryAccess registries) { return r.getResultItem(registries); }

    static Identifier oldId(OldRecipe<?> r) { return r.getId(); }

    static NonNullList<ItemStack> oldRemaining(OldRecipe<?> r, Container container) { return r.getRemainingItems(container); }

    static NonNullList<Ingredient> oldIngredients(OldRecipe<?> r) { return r.getIngredients(); }
}
