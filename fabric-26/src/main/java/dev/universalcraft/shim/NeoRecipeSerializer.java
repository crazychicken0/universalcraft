package dev.universalcraft.shim;

import com.mojang.serialization.MapCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.Recipe;

/** RecipeSerializer as mods up to 1.21.1 implement it; on 26.4 it is a record, made from one by {@link NeoRecipes}. */
public interface NeoRecipeSerializer<T extends Recipe<?>> {
    MapCodec<T> codec();

    StreamCodec<RegistryFriendlyByteBuf, T> streamCodec();
}
