package dev.universalcraft.shim;

import com.google.gson.JsonObject;
import com.mojang.serialization.MapCodec;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;

/**
 * RecipeSerializer as it was before 1.20.2, for mod classes that implemented it directly (rule "implement" in
 * tinkers3.rules). The game now reads recipes through {@link #codec()}, which hands the JSON to fromJson with the id of
 * the file being read, and sends them through {@link #streamCodec()}, which writes the id and then calls toNetwork.
 */
public interface OldRecipeSerializer<T extends Recipe<?>> extends RecipeSerializer<T> {
    /** fromJson(ResourceLocation, JsonObject) */
    T method_8121(ResourceLocation id, JsonObject json);

    /** fromNetwork(ResourceLocation, FriendlyByteBuf) */
    T method_8122(ResourceLocation id, FriendlyByteBuf buf);

    /** toNetwork(FriendlyByteBuf, Recipe) */
    void method_8124(FriendlyByteBuf buf, T recipe);

    @Override
    default MapCodec<T> codec() {
        return RecipeBridge.codec(this);
    }

    @Override
    default StreamCodec<RegistryFriendlyByteBuf, T> streamCodec() {
        return RecipeBridge.streamCodec(this);
    }

    static Recipe<?> oldFromJson(OldRecipeSerializer<?> s, ResourceLocation id, JsonObject json) { return s.method_8121(id, json); }

    static Recipe<?> oldFromNetwork(OldRecipeSerializer<?> s, ResourceLocation id, FriendlyByteBuf buf) { return s.method_8122(id, buf); }

    @SuppressWarnings("unchecked")
    static void oldToNetwork(OldRecipeSerializer<?> s, FriendlyByteBuf buf, Recipe<?> recipe) { ((OldRecipeSerializer<Recipe<?>>) s).method_8124(buf, recipe); }
}
