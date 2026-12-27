package dev.universalcraft.shim;

import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * recipes26: CampfireCookingRecipe as mods made before 1.20.2 extend it, for 26.4 (see R26SmeltingRecipe and the 1.21.10 copy). The game's recipe
 * takes its flags and book data as records and its result as a template, which cannot be empty: Mantle's
 * SmeltingResultRecipe passes an empty result and answers getResultItem itself, so the template (result(), which the
 * recipe book's display reads) is made from getResultItem when asked, and a recipe whose result is empty has no
 * display. The old methods keep the names they had in 1.20.1.
 */
public class R26CampfireRecipe extends CampfireCookingRecipe implements OldRecipe<SingleRecipeInput> {
    private final Identifier id;
    private final ItemStack oldResult;

    public R26CampfireRecipe(Identifier id, String group, CookingBookCategory category, Ingredient ingredient, ItemStack result, float experience, int cookingTime) {
        super(new Recipe.CommonInfo(true), new AbstractCookingRecipe.CookingBookInfo(category, group), ingredient, R26Cooking26.template(result), experience, cookingTime);
        this.id = id;
        this.oldResult = result;
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return matches(RecipeBridge.container(input), level);
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input) {
        return assemble(RecipeBridge.container(input), RecipeBridge.anyAccess());
    }

    @Override
    protected ItemStackTemplate result() {
        return R26Cooking26.template(getResultItem(RecipeBridge.anyAccess()));
    }

    @Override
    public List<RecipeDisplay> display() {
        return result() == null ? List.of() : super.display();
    }

    @Override
    public boolean matches(Container container, Level level) {
        return R26Cooking.firstSlotMatches(this, container);
    }

    @Override
    public ItemStack assemble(Container container, RegistryAccess registries) {
        return oldResult.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        return oldResult;
    }

    @Override
    public Identifier getId() {
        return id;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return R26Cooking.inputList(this);
    }
}
