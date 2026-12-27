package dev.universalcraft.shim;

import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * tinkers13 (26.4 copy, Mojang's names): stands in for the interface FinishedRecipe (removed in 1.20.2), a recipe
 * written out as JSON; Tinkers' Construct's generate_melting_recipes command writes recipes through it.
 * serializeRecipe is the game's default: the serializer's id as "type", then the recipe's own data.
 */
public interface T13FinishedRecipe {
    void serializeRecipeData(JsonObject json);

    default JsonObject serializeRecipe() {
        JsonObject json = new JsonObject();
        json.addProperty("type", BuiltInRegistries.RECIPE_SERIALIZER.getKey(T15Serializers.toGame(getType())).toString());
        serializeRecipeData(json);
        return json;
    }

    Identifier getId();

    /** tinkers15: the old serializer, as RecipeSerializer is in mods made before 1.20.2 (OldRecipeSerializer). */
    OldRecipeSerializer<?> getType();

    @Nullable
    JsonObject serializeAdvancement();

    @Nullable
    Identifier getAdvancementId();
}
