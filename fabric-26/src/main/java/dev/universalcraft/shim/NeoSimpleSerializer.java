package dev.universalcraft.shim;

import com.mojang.serialization.MapCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;

/** SimpleCraftingRecipeSerializer of 1.20.2 to 1.21.1: a crafting recipe with nothing but its book category. */
public class NeoSimpleSerializer<T extends CraftingRecipe> implements NeoRecipeSerializer<T> {
    private final NeoRecipeFactory<T> factory;

    public NeoSimpleSerializer(NeoRecipeFactory<T> factory) {
        this.factory = factory;
    }

    @Override
    public MapCodec<T> codec() {
        return CraftingBookCategory.CODEC.fieldOf("category").orElse(CraftingBookCategory.MISC)
                .xmap(factory::create, recipe -> recipe.category());
    }

    @Override
    public StreamCodec<RegistryFriendlyByteBuf, T> streamCodec() {
        return StreamCodec.of((buf, recipe) -> buf.writeEnum(recipe.category()),
                buf -> factory.create(buf.readEnum(CraftingBookCategory.class)));
    }
}
