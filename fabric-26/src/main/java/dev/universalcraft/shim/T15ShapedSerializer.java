package dev.universalcraft.shim;

import com.google.gson.JsonObject;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.ShapedRecipe;

/**
 * tinkers15: ShapedRecipe.Serializer as mods made before 1.20.2 extend it, for 26.4 (see the 1.21.10 copy), where the
 * class is gone and RecipeSerializer is a record: here it is an {@link OldRecipeSerializer} (rule "class" in
 * tinkers15-26.rules). The game reads a subclass's recipes through {@link T15Serializers}, so the subclass's overrides
 * are what it gets; super calls reach 1.20.1's format ({@link T15ShapedFormat}). The methods keep their 1.20.1 names:
 * the ShapedRecipe ones are the class's own, the bridges Java makes for the interface's call them, as in 1.20.1.
 */
public class T15ShapedSerializer implements OldRecipeSerializer<ShapedRecipe> {
    /** NeoForge 1.21.1's ShapedRecipe.Serializer had the game's codecs as constants. */
    public static final com.mojang.serialization.MapCodec<ShapedRecipe> CODEC = ShapedRecipe.MAP_CODEC;
    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, ShapedRecipe> STREAM_CODEC = ShapedRecipe.STREAM_CODEC;

    public T15ShapedSerializer() { }

    @Override
    public ShapedRecipe fromJson(Identifier id, JsonObject json) {
        return T15ShapedFormat.read(id, json);
    }

    @Override
    public ShapedRecipe fromNetwork(Identifier id, FriendlyByteBuf buf) {
        return T15ShapedFormat.readNet(id, buf);
    }

    @Override
    public void toNetwork(FriendlyByteBuf buf, ShapedRecipe recipe) {
        T15ShapedFormat.writeNet(buf, recipe);
    }
}
