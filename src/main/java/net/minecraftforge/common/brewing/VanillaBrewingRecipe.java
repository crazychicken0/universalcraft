package net.minecraftforge.common.brewing;

import dev.universalcraft.shim.T20Vanilla;
import net.minecraft.world.item.ItemStack;

/** The game's own brewing, as the first entry of the registry. Needs a running server, which holds the recipes. */
public class VanillaBrewingRecipe implements IBrewingRecipe {
    @Override
    public boolean isInput(ItemStack stack) {
        return T20Vanilla.isInput(stack);
    }

    @Override
    public boolean isIngredient(ItemStack stack) {
        return T20Vanilla.isIngredient(stack);
    }

    @Override
    public ItemStack getOutput(ItemStack input, ItemStack ingredient) {
        return T20Vanilla.output(input, ingredient);
    }
}
