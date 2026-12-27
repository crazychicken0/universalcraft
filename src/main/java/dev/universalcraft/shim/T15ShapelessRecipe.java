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
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;

/**
 * tinkers15: ShapelessRecipe as mods made before 1.20.2 extend it (Tinkers' ShapelessMaterialsRecipe; rule
 * "&lt;1.20.2 extend" in tinkers15.rules), with the old constructor (id, group, category, result, ingredients). The
 * game's matches and assemble call the old ones, which mods override; the old ones' own answers are the game's for the
 * same grid, as 1.20.1's were. The old methods carry their intermediary names. 26.4 has its own copy (fabric-26).
 */
public class T15ShapelessRecipe extends ShapelessRecipe implements OldCraftingRecipe {
    private final ResourceLocation id;
    private final NonNullList<Ingredient> oldIngredients;
    private final ItemStack oldResult;

    public T15ShapelessRecipe(ResourceLocation id, String group, CraftingBookCategory category, ItemStack result, NonNullList<Ingredient> ingredients) {
        super(group, category, result, ingredients);
        this.id = id;
        this.oldIngredients = ingredients;
        this.oldResult = result;
    }

    static ItemStack oldResult(T15ShapelessRecipe r) {
        return r.oldResult;
    }

    // ---- The game's methods, which ask the old ones ----

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return method_17730((CraftingContainer) RecipeBridge.container(input), level);
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return method_17729((CraftingContainer) RecipeBridge.container(input), RecipeBridge.access(registries));
    }

    // ---- The old methods ----

    /** matches(CraftingContainer, Level) */
    public boolean method_17730(CraftingContainer grid, Level level) {
        return super.matches(grid.asCraftInput(), level);
    }

    /** assemble(CraftingContainer, RegistryAccess) */
    public ItemStack method_17729(CraftingContainer grid, RegistryAccess registries) {
        return super.assemble(grid.asCraftInput(), registries);
    }

    /** matches(Container, Level): the bridge, for a crafting grid. */
    @Override
    public boolean method_8115(Container container, Level level) {
        return container instanceof CraftingContainer grid && method_17730(grid, level);
    }

    /** assemble(Container, RegistryAccess): the bridge. */
    @Override
    public ItemStack method_8116(Container container, RegistryAccess registries) {
        return method_17729((CraftingContainer) container, registries);
    }

    /** canCraftInDimensions: as many slots as ingredients */
    @Override
    public boolean method_8113(int width, int height) {
        return width * height >= oldIngredients.size();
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

    /** getIngredients */
    @Override
    public NonNullList<Ingredient> method_8117() {
        return oldIngredients;
    }
}
