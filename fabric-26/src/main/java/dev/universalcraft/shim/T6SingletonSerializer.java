package dev.universalcraft.shim;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/**
 * Stands in for LootPoolSingletonContainer.Serializer, for 26.4 (members under their 1.20.1 names; the entry class is
 * T6SingletonContainer there). See the 1.21.10 copy.
 */
@SuppressWarnings({"rawtypes", "unused"})
public abstract class T6SingletonSerializer<T extends T6SingletonContainer> extends T6EntrySerializer {
    public T6SingletonSerializer() {
    }

    @Override
    public void serializeCustom(JsonObject json, LootPoolEntryContainer entry, JsonSerializationContext context) {
        serializeCustom(json, T6SingletonContainer.of(entry), context);
    }

    public void serializeCustom(JsonObject json, T6SingletonContainer entry, JsonSerializationContext context) {
        if (entry.universalcraft$weight() != 1) json.addProperty("weight", entry.universalcraft$weight());
        if (entry.universalcraft$quality() != 0) json.addProperty("quality", entry.universalcraft$quality());
        LootItemFunction[] functions = entry.universalcraft$functions();
        if (functions.length > 0) json.add("functions", context.serialize(functions));
    }

    @Override
    public T6SingletonContainer deserializeCustom(JsonObject json, JsonDeserializationContext context, LootItemCondition[] conditions) {
        int weight = GsonHelper.getAsInt(json, "weight", 1);
        int quality = GsonHelper.getAsInt(json, "quality", 0);
        LootItemFunction[] functions = json.has("functions") ? context.deserialize(json.get("functions"), LootItemFunction[].class) : new LootItemFunction[0];
        return deserialize(json, context, weight, quality, conditions, functions);
    }

    protected abstract T6SingletonContainer deserialize(JsonObject json, JsonDeserializationContext context, int weight, int quality,
                                                        LootItemCondition[] conditions, LootItemFunction[] functions);
}
