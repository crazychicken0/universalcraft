package dev.universalcraft.shim;

import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;
import org.jetbrains.annotations.Nullable;

/**
 * tinkers13: stands in for the interface FinishedRecipe (net/minecraft/data/recipes, removed in 1.20.2): a recipe
 * written out as JSON. Data generation uses it, and so does a game: Tinkers' Construct's generate_melting_recipes
 * command writes recipes through it into a data pack, so it is translated, not stubbed. The members have the names
 * mods refer to them by (1.20.1 intermediary); serializeRecipe is the game's default: the serializer's id as "type",
 * then the recipe's own data. 26.4 has its own copy under Mojang's names.
 */
public interface T13FinishedRecipe {
    /** serializeRecipeData */
    void method_10416(JsonObject json);

    /** serializeRecipe */
    default JsonObject method_17799() {
        JsonObject json = new JsonObject();
        json.addProperty("type", BuiltInRegistries.RECIPE_SERIALIZER.getKey(method_17800()).toString());
        method_10416(json);
        return json;
    }

    /** getId */
    ResourceLocation method_10417();

    /** getType */
    RecipeSerializer<?> method_17800();

    /** serializeAdvancement */
    @Nullable
    JsonObject method_10415();

    /** getAdvancementId */
    @Nullable
    ResourceLocation method_10418();
}
