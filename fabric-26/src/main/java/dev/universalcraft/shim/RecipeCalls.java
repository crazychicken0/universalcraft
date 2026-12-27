package dev.universalcraft.shim;

import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;

/** The copy for 26.4, where assemble takes no registries. Used by RecipeBridge. */
final class RecipeCalls {
    private RecipeCalls() { }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static ItemStack assemble(Recipe r, RecipeInput input, RegistryAccess registries) {
        return r.assemble(input);
    }
}