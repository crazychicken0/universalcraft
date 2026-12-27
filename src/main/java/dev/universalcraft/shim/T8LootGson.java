package dev.universalcraft.shim;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonSerializer;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;

/**
 * 1.20.1's loot Gson (Deserializers.createLootTableSerializer, which Forge's LootModifierManager.GSON_INSTANCE was):
 * conditions, functions, pool entries and number providers, and arrays of them, read and written by the game's codecs
 * as tinkers6's loot codec reads nested loot (T6LootCodec), with the registries of the data being read when there are
 * any (T6LootCodec.withOps). Types this target no longer has a codec for are left to plain Gson.
 */
public final class T8LootGson {
    private T8LootGson() { }

    public static Gson create() {
        GsonBuilder b = new GsonBuilder();
        Object adapter = adapter();
        for (Class<?> c : new Class<?>[] {LootItemCondition.class, LootItemFunction.class, LootPoolEntryContainer.class, NumberProvider.class}) {
            if (T6LootGame.codecFor(c) != null) b.registerTypeHierarchyAdapter(c, adapter);
        }
        return b.create();
    }

    private static Object adapter() {
        record Adapter() implements JsonSerializer<Object>, JsonDeserializer<Object> {
            @Override
            public Object deserialize(com.google.gson.JsonElement json, java.lang.reflect.Type type, com.google.gson.JsonDeserializationContext context) {
                return T6LootCodec.read(json, type);
            }

            @Override
            public com.google.gson.JsonElement serialize(Object value, java.lang.reflect.Type type, com.google.gson.JsonSerializationContext context) {
                return T6LootCodec.write(value);
            }
        }
        return new Adapter();
    }
}
