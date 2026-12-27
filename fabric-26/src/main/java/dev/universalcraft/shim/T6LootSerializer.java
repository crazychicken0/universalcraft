package dev.universalcraft.shim;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;

/**
 * Stands in for loot's Serializer (removed in 1.20.5). The copy for 26.4, where the members keep their 1.20.1 names.
 * See the 1.21.10 copy.
 */
public interface T6LootSerializer<T> {
    void serialize(JsonObject json, T value, JsonSerializationContext context);

    T deserialize(JsonObject json, JsonDeserializationContext context);

    @SuppressWarnings("unchecked")
    default void universalcraft$serialize(JsonObject json, Object value, JsonSerializationContext context) {
        serialize(json, (T) value, context);
    }

    default Object universalcraft$deserialize(JsonObject json, JsonDeserializationContext context) {
        return deserialize(json, context);
    }
}
