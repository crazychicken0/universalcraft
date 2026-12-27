package dev.universalcraft.shim;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;

/**
 * Stands in for loot's Serializer (removed in 1.20.5, when loot moved to codecs): the Gson reader and writer of a
 * loot condition, function or pool entry. T6LootCodec turns one into the MapCodec the game registers today. The
 * members have the intermediary names of 1.20.1 (serialize, deserialize).
 */
public interface T6LootSerializer<T> {
    /** serialize */
    void method_516(JsonObject json, T value, JsonSerializationContext context);

    /** deserialize */
    T method_517(JsonObject json, JsonDeserializationContext context);

    /** serialize, under one name on every target, for UniversalCraft's own classes. */
    @SuppressWarnings("unchecked")
    default void universalcraft$serialize(JsonObject json, Object value, JsonSerializationContext context) {
        method_516(json, (T) value, context);
    }

    /** deserialize, under one name on every target. */
    default Object universalcraft$deserialize(JsonObject json, JsonDeserializationContext context) {
        return method_517(json, context);
    }
}
