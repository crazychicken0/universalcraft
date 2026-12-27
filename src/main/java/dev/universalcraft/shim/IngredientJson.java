package dev.universalcraft.shim;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSyntaxException;
import com.mojang.serialization.JsonOps;
import java.util.Iterator;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.crafting.Ingredient;

/** Ingredients in the JSON and network forms mods made before 1.20.5 used. */
public final class IngredientJson {
    private IngredientJson() { }

    /** Reads an old ingredient; as in 1.20.1, an empty list gives the empty ingredient. */
    public static Ingredient fromJson(JsonElement json) {
        return fromJsonMaybeEmpty(json, true);
    }

    /**
     * Reads an old ingredient as Forge's patched Ingredient.fromJson did (which for plain JSON is what the game did):
     * custom "type"s through Forge's ingredient serializers, mixed lists and the empty one as Forge ingredients.
     */
    public static Ingredient fromJsonMaybeEmpty(JsonElement json, boolean allowEmpty) {
        return dev.universalcraft.forge.ForgeIngredients.fromJson(json, allowEmpty);
    }

    /** Reads a plain old ingredient by rewriting it to the new format and parsing with the game codec. */
    public static Ingredient vanillaFromJson(JsonElement json) {
        JsonElement newJson = toNew(json);
        return Ingredient.CODEC.parse(
                        WorldRegistries.current().createSerializationContext(JsonOps.INSTANCE), newJson)
                .getOrThrow(JsonSyntaxException::new);
    }

    /** Encodes an ingredient with the game codec and rewrites it to the old JSON format; Forge's write their own. */
    public static JsonElement toJson(Ingredient ingredient) {
        if (ingredient instanceof net.minecraftforge.common.crafting.AbstractIngredient a) return a.toJson();
        JsonElement newJson = Ingredient.CODEC.encodeStart(
                        WorldRegistries.current().createSerializationContext(JsonOps.INSTANCE), ingredient)
                .getOrThrow(IllegalStateException::new);
        if (newJson.isJsonPrimitive()) {
            return toOldEntry(newJson.getAsString());
        }
        if (newJson.isJsonArray()) {
            JsonArray oldArray = new JsonArray();
            for (JsonElement element : newJson.getAsJsonArray()) {
                oldArray.add(toOldEntry(element.getAsString()));
            }
            return oldArray;
        }
        throw new IllegalStateException("Unexpected encoded ingredient: " + newJson);
    }

    /** Writes an ingredient in the network format. */
    public static void toNetwork(Ingredient ingredient, FriendlyByteBuf buf) {
        if (dev.universalcraft.forge.ForgeIngredients.toNetwork(ingredient, buf)) return; // Forge's: -1, type, data
        Ingredient.CONTENTS_STREAM_CODEC.encode(wrap(buf), ingredient);
    }

    /** Reads an ingredient from the network format. */
    public static Ingredient fromNetwork(FriendlyByteBuf buf) {
        Ingredient forge = dev.universalcraft.forge.ForgeIngredients.fromNetwork(buf);
        if (forge != null) return forge;
        return Ingredient.CONTENTS_STREAM_CODEC.decode(wrap(buf));
    }

    private static RegistryFriendlyByteBuf wrap(FriendlyByteBuf buf) {
        return buf instanceof RegistryFriendlyByteBuf r
                ? r
                : new RegistryFriendlyByteBuf(buf, WorldRegistries.current());
    }

    private static JsonElement toNew(JsonElement json) {
        if (json.isJsonObject()) {
            return entryObjectToNew(json);
        }
        if (json.isJsonArray()) {
            return listToNew(json.getAsJsonArray());
        }
        throw new JsonSyntaxException("Ingredient must be a JSON object or array");
    }

    private static JsonElement listToNew(JsonArray array) {
        if (array.size() == 0) {
            throw new JsonSyntaxException("empty ingredients no longer exist");
        }
        Iterator<JsonElement> iterator = array.iterator();
        if (array.size() == 1) {
            return entryObjectToNew(iterator.next());
        }
        JsonArray result = new JsonArray();
        int tags = 0;
        while (iterator.hasNext()) {
            JsonElement entry = entryObjectToNew(iterator.next());
            if (entry.getAsString().startsWith("#")) {
                tags++;
            }
            result.add(entry);
        }
        if (tags > 1) {
            throw new JsonSyntaxException("An ingredient list cannot hold two tags");
        }
        if (tags == 1) {
            throw new JsonSyntaxException("An ingredient list cannot mix tags with items");
        }
        return result;
    }

    private static JsonElement entryObjectToNew(JsonElement element) {
        if (!element.isJsonObject()) {
            throw new JsonSyntaxException("Each ingredient must be a JSON object");
        }
        JsonObject object = element.getAsJsonObject();
        if (object.has("type")) {
            throw new JsonSyntaxException("Custom ingredient types are not supported");
        }
        if (object.size() != 1) {
            throw new JsonSyntaxException("Ingredient must have exactly one of \"item\" or \"tag\"");
        }
        if (object.has("item")) {
            return new JsonPrimitive(object.get("item").getAsString());
        }
        if (object.has("tag")) {
            return new JsonPrimitive("#" + object.get("tag").getAsString());
        }
        throw new JsonSyntaxException("Ingredient must have exactly one of \"item\" or \"tag\"");
    }

    private static JsonObject toOldEntry(String value) {
        JsonObject object = new JsonObject();
        if (value.startsWith("#")) {
            object.addProperty("tag", value.substring(1));
        } else {
            object.addProperty("item", value);
        }
        return object;
    }
}
