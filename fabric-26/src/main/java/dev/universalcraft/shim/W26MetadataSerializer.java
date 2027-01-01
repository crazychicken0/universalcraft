package dev.universalcraft.shim;

import com.google.gson.JsonObject;

/** The read-only section parser implemented by old packs and by the old game's metadata types. */
public interface W26MetadataSerializer<T> {
    String getMetadataSectionName();

    T fromJson(JsonObject json);
}
