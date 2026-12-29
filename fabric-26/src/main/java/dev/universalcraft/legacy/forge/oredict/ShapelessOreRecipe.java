package dev.universalcraft.legacy.forge.oredict;

import dev.universalcraft.legacy.IRecipe;
import dev.universalcraft.legacy.forge.registries.IForgeRegistryEntry;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public class ShapelessOreRecipe extends IForgeRegistryEntry.Impl<IRecipe> implements IRecipe {
    protected final NonNullList<?> input;
    protected final ItemStack output;

    public ShapelessOreRecipe(Identifier group, NonNullList<?> input, ItemStack output) {
        this.input = input;
        this.output = output;
    }
}
