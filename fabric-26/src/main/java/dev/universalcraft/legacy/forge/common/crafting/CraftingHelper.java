package dev.universalcraft.legacy.forge.common.crafting;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.universalcraft.legacy.Legacy;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

public class CraftingHelper {
    public static class ShapedPrimer {
        public int width, height;
        public boolean mirrored;
        public NonNullList<Ingredient> input;
    }

    public static Ingredient getIngredient(JsonElement json, JsonContext context) {
        Legacy.unsupported("recipes read by a mod's own code");
        return null;
    }

    public static ItemStack getItemStack(JsonObject json, JsonContext context) {
        Legacy.unsupported("recipes read by a mod's own code");
        return ItemStack.EMPTY;
    }
}
