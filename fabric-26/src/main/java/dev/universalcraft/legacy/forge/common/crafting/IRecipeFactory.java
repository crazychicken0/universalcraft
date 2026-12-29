package dev.universalcraft.legacy.forge.common.crafting;

import com.google.gson.JsonObject;
import dev.universalcraft.legacy.IRecipe;

public interface IRecipeFactory {
    IRecipe parse(JsonContext context, JsonObject json);
}
