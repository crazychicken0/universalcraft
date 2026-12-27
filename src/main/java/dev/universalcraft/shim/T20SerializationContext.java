package dev.universalcraft.shim;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.List;

/** 1.20.1's SerializationContext (class_5267). */
public class T20SerializationContext {
    /** INSTANCE */
    public static final T20SerializationContext field_24420 = new T20SerializationContext();

    public static final T20SerializationContext INSTANCE = field_24420;

    public JsonElement serializeConditions(LootItemCondition[] conditions) {
        return encode(conditions);
    }

    /** serializeConditions */
    public JsonElement method_27849(LootItemCondition[] conditions) {
        return encode(conditions);
    }

    static JsonElement encode(LootItemCondition[] conditions) {
        return LootItemCondition.DIRECT_CODEC.listOf().encodeStart(JsonOps.INSTANCE, List.of(conditions)).getOrThrow();
    }
}
