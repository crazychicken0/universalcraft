package dev.universalcraft.shim;

import com.mojang.serialization.MapCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.Recipe;

/** RecipeSerializer as mods up to 1.21.1 implement it; on 26.4 it is a record, made from one by {@link NeoRecipes}. */
public interface NeoRecipeSerializer<T extends Recipe<?>> {
    /** RecipeSerializer's constants, which moved to the recipe classes. */
    NeoRecipeSerializer SHAPED_RECIPE = NeoRecipes.toMod(net.minecraft.world.item.crafting.ShapedRecipe.SERIALIZER);
    NeoRecipeSerializer SHAPELESS_RECIPE = NeoRecipes.toMod(net.minecraft.world.item.crafting.ShapelessRecipe.SERIALIZER);

    MapCodec<T> codec();

    StreamCodec<RegistryFriendlyByteBuf, T> streamCodec();
}
