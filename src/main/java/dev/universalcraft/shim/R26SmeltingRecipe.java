package dev.universalcraft.shim;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;

/**
 * recipes26: SmeltingRecipe as mods made before 1.20.2 extend it (Mantle's SmeltingResultRecipe; rule "&lt;1.20.2
 * extend" in recipes26.rules), with the old constructor (id, group, category, ingredient, result, experience, time).
 * The game's matches, assemble and result (the recipe book's display) ask the old methods, which mods override; their
 * own answers are 1.20.1's. Old methods carry their intermediary names. Siblings: R26BlastingRecipe, R26SmokingRecipe,
 * R26CampfireRecipe. 26.4 has its own copy.
 */
public class R26SmeltingRecipe extends SmeltingRecipe implements OldRecipe<SingleRecipeInput> {
    private final ResourceLocation id;
    private final ItemStack oldResult;

    public R26SmeltingRecipe(ResourceLocation id, String group, CookingBookCategory category, Ingredient ingredient, ItemStack result, float experience, int cookingTime) {
        super(group, category, ingredient, result, experience, cookingTime);
        this.id = id;
        this.oldResult = result;
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return method_8115(RecipeBridge.container(input), level);
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
        return method_8116(RecipeBridge.container(input), RecipeBridge.access(registries));
    }

    @Override
    protected ItemStack result() {
        return method_8110(RecipeBridge.anyAccess());
    }

    /** matches(Container, Level) */
    @Override
    public boolean method_8115(Container container, Level level) {
        return R26Cooking.firstSlotMatches(this, container);
    }

    /** assemble(Container, RegistryAccess) */
    @Override
    public ItemStack method_8116(Container container, RegistryAccess registries) {
        return oldResult.copy();
    }

    /** canCraftInDimensions */
    @Override
    public boolean method_8113(int width, int height) {
        return true;
    }

    /** getResultItem(RegistryAccess) */
    @Override
    public ItemStack method_8110(RegistryAccess registries) {
        return oldResult;
    }

    /** getId */
    @Override
    public ResourceLocation method_8114() {
        return id;
    }

    /** getIngredients */
    @Override
    public NonNullList<Ingredient> method_8117() {
        return R26Cooking.inputList(this);
    }
}
