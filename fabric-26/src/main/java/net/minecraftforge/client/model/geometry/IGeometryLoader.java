package net.minecraftforge.client.model.geometry;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

/** Forge's reader of a model file whose "loader" names it. */
public interface IGeometryLoader<T extends IUnbakedGeometry<T>> {
    T read(JsonObject json, JsonDeserializationContext context) throws JsonParseException;
}
