package dev.universalcraft.shim;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraftforge.common.brewing.BrewingRecipeRegistry;
import net.minecraftforge.common.brewing.IBrewingRecipe;
import net.minecraftforge.common.brewing.VanillaBrewingRecipe;

/** tinkers20: what mods have added to brewing (never the game's own recipes), as the brewing stand mixins ask it. */
public final class T20Brewing {
    private T20Brewing() {
    }

    public static boolean isInput(ItemStack stack) {
        if (stack.isEmpty()) return false;
        for (IBrewingRecipe recipe : BrewingRecipeRegistry.getRecipes()) {
            if (!(recipe instanceof VanillaBrewingRecipe) && recipe.isInput(stack)) return true;
        }
        for (T20PotionMix<?> mix : T20PotionBrewing.field_8959) {
            if (mix.fromValue() == stack.getItem()) return true;
        }
        return false;
    }

    public static boolean isIngredient(ItemStack stack) {
        if (stack.isEmpty()) return false;
        for (IBrewingRecipe recipe : BrewingRecipeRegistry.getRecipes()) {
            if (!(recipe instanceof VanillaBrewingRecipe) && recipe.isIngredient(stack)) return true;
        }
        for (T20PotionMix<?> mix : T20PotionBrewing.field_8956) {
            if (mix.field_8960.test(stack)) return true;
        }
        for (T20PotionMix<?> mix : T20PotionBrewing.field_8959) {
            if (mix.field_8960.test(stack)) return true;
        }
        return false;
    }

    /** The mods' result for one bottle, or empty. */
    public static ItemStack output(ItemStack input, ItemStack ingredient) {
        if (input.isEmpty() || input.getCount() != 1 || ingredient.isEmpty()) return ItemStack.EMPTY;
        for (IBrewingRecipe recipe : BrewingRecipeRegistry.getRecipes()) {
            if (recipe instanceof VanillaBrewingRecipe) continue;
            ItemStack output = recipe.getOutput(input, ingredient);
            if (!output.isEmpty()) return output;
        }
        ItemStack container = containerOutput(input, ingredient);
        return container.isEmpty() ? potionOutput(input, ingredient) : container;
    }

    static ItemStack containerOutput(ItemStack input, ItemStack ingredient) {
        for (T20PotionMix<?> mix : T20PotionBrewing.field_8959) {
            if (mix.fromValue() == input.getItem() && mix.field_8960.test(ingredient)) {
                ItemStack output = new ItemStack((net.minecraft.world.item.Item) mix.toValue());
                PotionContents contents = input.get(DataComponents.POTION_CONTENTS);
                if (contents != null) output.set(DataComponents.POTION_CONTENTS, contents);
                return output;
            }
        }
        return ItemStack.EMPTY;
    }

    static ItemStack potionOutput(ItemStack input, ItemStack ingredient) {
        // getItem(), not ItemStack.is(Item): 26.4 has no such method, and the port would leave this out
        var item = input.getItem();
        if (item != Items.POTION && item != Items.SPLASH_POTION && item != Items.LINGERING_POTION) return ItemStack.EMPTY;
        PotionContents contents = input.get(DataComponents.POTION_CONTENTS);
        if (contents == null || contents.potion().isEmpty()) return ItemStack.EMPTY;
        for (T20PotionMix<?> mix : T20PotionBrewing.field_8956) {
            if (mix.fromValue() == contents.potion().get().value() && mix.field_8960.test(ingredient)) {
                ItemStack output = input.copy();
                output.set(DataComponents.POTION_CONTENTS, new PotionContents(mix.toPotion()));
                return output;
            }
        }
        return ItemStack.EMPTY;
    }
}
