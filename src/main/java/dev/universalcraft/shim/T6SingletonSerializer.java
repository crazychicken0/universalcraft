package dev.universalcraft.shim;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/**
 * Stands in for LootPoolSingletonContainer.Serializer and its base LootPoolEntryContainer.Serializer (removed in
 * 1.20.5), as 1.20.1 had them: "conditions", "weight" (1), "quality" (0) and "functions" are read and written here,
 * the rest by the mod's subclass. Members under their 1.20.1 intermediary names, erased as mods expect them.
 */
@SuppressWarnings({"rawtypes", "unused"})
public abstract class T6SingletonSerializer<T extends LootPoolSingletonContainer> implements T6LootSerializer {
    public T6SingletonSerializer() {
    }

    /** LootPoolEntryContainer.Serializer.serialize */
    public void method_29320(JsonObject json, LootPoolEntryContainer entry, JsonSerializationContext context) {
        LootItemCondition[] conditions = T6SingletonContainer.of(entry).universalcraft$conditions();
        if (conditions.length > 0) json.add("conditions", context.serialize(conditions));
        method_422(json, entry, context);
    }

    /** LootPoolEntryContainer.Serializer.deserialize */
    public LootPoolEntryContainer method_29319(JsonObject json, JsonDeserializationContext context) {
        LootItemCondition[] conditions = json.has("conditions") ? context.deserialize(json.get("conditions"), LootItemCondition[].class) : new LootItemCondition[0];
        return method_424(json, context, conditions);
    }

    @Override
    public void method_516(JsonObject json, Object value, JsonSerializationContext context) {
        method_29320(json, (LootPoolEntryContainer) value, context);
    }

    @Override
    public Object method_517(JsonObject json, JsonDeserializationContext context) {
        return method_29319(json, context);
    }

    /** serializeCustom(JsonObject, LootPoolEntryContainer, JsonSerializationContext) */
    public void method_422(JsonObject json, LootPoolEntryContainer entry, JsonSerializationContext context) {
        method_442(json, (LootPoolSingletonContainer) entry, context);
    }

    /** serializeCustom(JsonObject, LootPoolSingletonContainer, JsonSerializationContext) */
    public void method_442(JsonObject json, LootPoolSingletonContainer entry, JsonSerializationContext context) {
        T6SingletonContainer e = T6SingletonContainer.of(entry);
        if (e.universalcraft$weight() != 1) json.addProperty("weight", e.universalcraft$weight());
        if (e.universalcraft$quality() != 0) json.addProperty("quality", e.universalcraft$quality());
        LootItemFunction[] functions = e.universalcraft$functions();
        if (functions.length > 0) json.add("functions", context.serialize(functions));
    }

    /** deserializeCustom(JsonObject, JsonDeserializationContext, LootItemCondition[]) returning LootPoolEntryContainer */
    public LootPoolEntryContainer method_424(JsonObject json, JsonDeserializationContext context, LootItemCondition[] conditions) {
        return method_441(json, context, conditions);
    }

    /** deserializeCustom, returning LootPoolSingletonContainer */
    public LootPoolSingletonContainer method_441(JsonObject json, JsonDeserializationContext context, LootItemCondition[] conditions) {
        int weight = GsonHelper.getAsInt(json, "weight", 1);
        int quality = GsonHelper.getAsInt(json, "quality", 0);
        LootItemFunction[] functions = json.has("functions") ? context.deserialize(json.get("functions"), LootItemFunction[].class) : new LootItemFunction[0];
        return method_443(json, context, weight, quality, conditions, functions);
    }

    /** deserialize(JsonObject, JsonDeserializationContext, int, int, LootItemCondition[], LootItemFunction[]) */
    protected abstract LootPoolSingletonContainer method_443(JsonObject json, JsonDeserializationContext context, int weight, int quality,
                                                             LootItemCondition[] conditions, LootItemFunction[] functions);
}
