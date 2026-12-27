package dev.universalcraft.shim;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSerializationContext;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import net.minecraft.resources.RegistryOps;

import java.lang.reflect.Array;
import java.lang.reflect.Type;
import java.util.Map;
import java.util.stream.Stream;

/**
 * A 1.20.1 loot Gson serializer as the MapCodec the game dispatches to since 1.20.5. Decoding turns the map into a
 * JsonObject (through JsonOps) and asks the serializer; encoding asks the serializer for a JsonObject and copies its
 * entries out. The type key ("condition", "function", "type") stays in the object as it did for the old serializers.
 * Conditions, functions, entries and number providers nested in it go through the game's own codecs, with the
 * registries of the data being read.
 */
public final class T6LootCodec extends MapCodec<Object> {
    private static final ThreadLocal<DynamicOps<JsonElement>> OPS = new ThreadLocal<>();
    private static final Gson GSON = new Gson();
    static final JsonDeserializationContext READ = T6LootCodec::read;
    static final JsonSerializationContext WRITE = new JsonSerializationContext() {
        @Override
        public JsonElement serialize(Object src) {
            return write(src);
        }

        @Override
        public JsonElement serialize(Object src, Type typeOfSrc) {
            return write(src);
        }
    };

    private final T6LootSerializer<?> serializer;

    public T6LootCodec(T6LootSerializer<?> serializer) {
        this.serializer = serializer;
    }

    public T6LootSerializer<?> serializer() {
        return serializer;
    }

    @Override
    public <T> Stream<T> keys(DynamicOps<T> ops) {
        return Stream.empty();
    }

    @Override
    public <T> DataResult<Object> decode(DynamicOps<T> ops, MapLike<T> input) {
        JsonObject json = new JsonObject();
        input.entries().forEach(entry -> ops.getStringValue(entry.getFirst()).result()
                .ifPresent(key -> json.add(key, ops.convertTo(JsonOps.INSTANCE, entry.getSecond()))));
        DynamicOps<JsonElement> outer = OPS.get();
        OPS.set(jsonOps(ops));
        try {
            Object value = serializer.universalcraft$deserialize(json, READ);
            return value == null ? DataResult.error(() -> "Loot serializer " + serializer.getClass().getName() + " read nothing from " + json)
                    : DataResult.success(value);
        } catch (RuntimeException e) {
            return DataResult.error(() -> "Loot serializer " + serializer.getClass().getName() + " failed: " + e.getMessage());
        } finally {
            OPS.set(outer);
        }
    }

    @Override
    public <T> RecordBuilder<T> encode(Object input, DynamicOps<T> ops, RecordBuilder<T> prefix) {
        JsonObject json = new JsonObject();
        DynamicOps<JsonElement> outer = OPS.get();
        OPS.set(jsonOps(ops));
        try {
            serializer.universalcraft$serialize(json, input, WRITE);
        } catch (RuntimeException e) {
            return prefix.withErrorsFrom(DataResult.error(() -> "Loot serializer " + serializer.getClass().getName() + " failed: " + e.getMessage()));
        } finally {
            OPS.set(outer);
        }
        for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
            prefix.add(entry.getKey(), JsonOps.INSTANCE.convertTo(ops, entry.getValue()));
        }
        return prefix;
    }

    @Override
    public String toString() {
        return "UniversalCraft loot codec[" + serializer.getClass().getName() + "]";
    }

    /**
     * Runs body with these ops (and their registries) for the nested loot read and written meanwhile through the old
     * Gson contexts, as decode does; for readers outside a loot codec such as Forge's loot modifiers (tinkers8).
     */
    public static <R> R withOps(DynamicOps<?> ops, java.util.function.Supplier<R> body) {
        DynamicOps<JsonElement> outer = OPS.get();
        OPS.set(jsonOps(ops));
        try {
            return body.get();
        } finally {
            OPS.set(outer);
        }
    }

    private static <T> DynamicOps<JsonElement> jsonOps(DynamicOps<T> ops) {
        return ops instanceof RegistryOps<T> registryOps ? registryOps.withParent(JsonOps.INSTANCE) : JsonOps.INSTANCE;
    }

    private static DynamicOps<JsonElement> ops() {
        DynamicOps<JsonElement> ops = OPS.get();
        return ops != null ? ops : JsonOps.INSTANCE;
    }

    /** What the 1.20.1 loot Gson read for the types it had adapters for; other types as plain Gson does. */
    @SuppressWarnings("unchecked")
    static <V> V read(JsonElement json, Type type) {
        if (type instanceof Class<?> c && c.isArray() && T6LootGame.codecFor(c.getComponentType()) != null) {
            if (!json.isJsonArray()) throw new JsonParseException("Expected an array of " + c.getComponentType().getSimpleName() + ", was " + json);
            JsonArray array = json.getAsJsonArray();
            Object out = Array.newInstance(c.getComponentType(), array.size());
            for (int i = 0; i < array.size(); i++) Array.set(out, i, read(array.get(i), c.getComponentType()));
            return (V) out;
        }
        Codec<?> codec = T6LootGame.codecFor(type);
        if (codec == null) return GSON.fromJson(json, type);
        return (V) codec.parse(ops(), json).getOrThrow(JsonParseException::new);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static JsonElement write(Object value) {
        if (value == null) return JsonNull.INSTANCE;
        if (value.getClass().isArray() && T6LootGame.codecFor(value.getClass().getComponentType()) != null) {
            JsonArray array = new JsonArray();
            for (int i = 0; i < Array.getLength(value); i++) array.add(write(Array.get(value, i)));
            return array;
        }
        Codec codec = T6LootGame.codecForValue(value);
        if (codec == null) return GSON.toJsonTree(value);
        DataResult<JsonElement> result = codec.encodeStart(ops(), value);
        return result.getOrThrow(message -> new JsonParseException(String.valueOf(message)));
    }
}
