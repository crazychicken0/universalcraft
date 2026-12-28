package dev.universalcraft.shim;

import com.google.gson.JsonObject;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;

/** SimpleCraftingRecipeSerializer of 1.20.1: a crafting recipe with nothing but its book category. */
public class C27SimpleSerializer<T extends CraftingRecipe> implements OldRecipeSerializer<T> {
    private final C27RecipeFactory<T> factory;

    public C27SimpleSerializer(C27RecipeFactory<T> factory) {
        this.factory = factory;
    }

    @Override
    public T method_8121(ResourceLocation id, JsonObject json) {
        String name = json.has("category") ? json.get("category").getAsString() : "";
        CraftingBookCategory category = CraftingBookCategory.MISC;
        for (CraftingBookCategory c : CraftingBookCategory.values()) {
            if (c.getSerializedName().equals(name)) category = c;
        }
        return factory.create(id, category);
    }

    @Override
    public T method_8122(ResourceLocation id, FriendlyByteBuf buf) {
        return factory.create(id, buf.readEnum(CraftingBookCategory.class));
    }

    @Override
    public void method_8124(FriendlyByteBuf buf, T recipe) {
        buf.writeEnum(recipe.category());
    }
}