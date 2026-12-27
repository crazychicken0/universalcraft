package dev.universalcraft.shim;

import com.google.gson.JsonObject;
import com.mojang.serialization.MapCodec;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.ShapedRecipe;

/**
 * tinkers15: ShapedRecipe.Serializer as mods made before 1.20.2 extend it (Mantle's ShapedFallbackRecipe.Serializer;
 * rule "&lt;1.20.2 extend" in tinkers15.rules). Its own methods read and write 1.20.1's format
 * ({@link T15ShapedFormat}); the game reads recipes of the mod's subclass through {@link OldRecipeSerializer}, so the
 * subclass's overrides are what the game gets. The old methods carry their intermediary names: method_8164 / 8163 /
 * 8165 are the shaped ones (fromJson, fromNetwork, toNetwork returning or taking ShapedRecipe), method_8121 / 8122 /
 * 8124 those of RecipeSerializer. 26.4 has its own copy (fabric-26).
 */
public class T15ShapedSerializer extends ShapedRecipe.Serializer implements OldRecipeSerializer<ShapedRecipe> {
    public T15ShapedSerializer() { }

    /** fromJson(ResourceLocation, JsonObject)ShapedRecipe */
    public ShapedRecipe method_8164(ResourceLocation id, JsonObject json) {
        return T15ShapedFormat.read(id, json);
    }

    /** fromNetwork(ResourceLocation, FriendlyByteBuf)ShapedRecipe */
    public ShapedRecipe method_8163(ResourceLocation id, FriendlyByteBuf buf) {
        return T15ShapedFormat.readNet(id, buf);
    }

    /** toNetwork(FriendlyByteBuf, ShapedRecipe) */
    public void method_8165(FriendlyByteBuf buf, ShapedRecipe recipe) {
        T15ShapedFormat.writeNet(buf, recipe);
    }

    // RecipeSerializer's old methods, which 1.20.1's class bridged to the shaped ones (so a subclass's override of
    // either is reached).

    @Override
    public ShapedRecipe method_8121(ResourceLocation id, JsonObject json) {
        return method_8164(id, json);
    }

    @Override
    public ShapedRecipe method_8122(ResourceLocation id, FriendlyByteBuf buf) {
        return method_8163(id, buf);
    }

    @Override
    public void method_8124(FriendlyByteBuf buf, ShapedRecipe recipe) {
        method_8165(buf, recipe);
    }

    /** The game reads the recipe file with the old fromJson, the subclass's if it has one. */
    @Override
    public MapCodec<ShapedRecipe> codec() {
        return RecipeBridge.codec(this);
    }

    @Override
    public StreamCodec<RegistryFriendlyByteBuf, ShapedRecipe> streamCodec() {
        return RecipeBridge.streamCodec(this);
    }
}
