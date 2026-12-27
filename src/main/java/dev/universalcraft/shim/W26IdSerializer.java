package dev.universalcraft.shim;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import java.lang.reflect.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

/**
 * ResourceLocation.Serializer of 1.20.4 and older (world26): Gson reads an id from a string and writes it as one. The
 * game dropped it with Gson in favour of codecs; this does what it did.
 */
public class W26IdSerializer implements JsonDeserializer<ResourceLocation>, JsonSerializer<ResourceLocation> {
    @Override
    public ResourceLocation deserialize(JsonElement json, Type type, JsonDeserializationContext context) throws JsonParseException {
        return ResourceLocation.parse(GsonHelper.convertToString(json, "location"));
    }

    @Override
    public JsonElement serialize(ResourceLocation id, Type type, JsonSerializationContext context) {
        return new JsonPrimitive(id.toString());
    }
}
