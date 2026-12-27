package dev.universalcraft.shim;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/**
 * 1.20.1's LootPoolEntryContainer.Serializer, for 26.4 only: the base of T6SingletonSerializer, there so that the
 * two deserializeCustom methods 1.20.1 had (returning an entry, and a single entry) both exist, as mods' bridges call them.
 */
@SuppressWarnings({"rawtypes", "unused"})
public abstract class T6EntrySerializer implements T6LootSerializer {
    public void serialize(JsonObject json, LootPoolEntryContainer entry, JsonSerializationContext context) {
        LootItemCondition[] conditions = T6SingletonContainer.of(entry).universalcraft$conditions();
        if (conditions.length > 0) json.add("conditions", context.serialize(conditions));
        serializeCustom(json, entry, context);
    }

    @Override
    public void serialize(JsonObject json, Object value, JsonSerializationContext context) {
        serialize(json, (LootPoolEntryContainer) value, context);
    }

    @Override
    public LootPoolEntryContainer deserialize(JsonObject json, JsonDeserializationContext context) {
        LootItemCondition[] conditions = json.has("conditions") ? context.deserialize(json.get("conditions"), LootItemCondition[].class) : new LootItemCondition[0];
        return deserializeCustom(json, context, conditions);
    }

    public abstract void serializeCustom(JsonObject json, LootPoolEntryContainer entry, JsonSerializationContext context);

    public abstract LootPoolEntryContainer deserializeCustom(JsonObject json, JsonDeserializationContext context, LootItemCondition[] conditions);
}
