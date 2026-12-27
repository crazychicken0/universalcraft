package dev.universalcraft.shim;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/**
 * Stands in for LootItemConditionalFunction.Serializer, for 26.4 (members under their 1.20.1 names). See the 1.21.10
 * copy. Reads 1.20.1's "conditions" list.
 */
@SuppressWarnings({"rawtypes", "unused"})
public abstract class T6ConditionalFunctionSerializer<T extends LootItemConditionalFunction> implements T6LootSerializer {
    public T6ConditionalFunctionSerializer() {
    }

    public void serialize(JsonObject json, LootItemConditionalFunction function, JsonSerializationContext context) {
        LootItemCondition[] conditions = T6ConditionalFunction.conditionsOf(function);
        if (conditions.length > 0) json.add("conditions", context.serialize(conditions));
    }

    @Override
    public void serialize(JsonObject json, Object value, JsonSerializationContext context) {
        serialize(json, (LootItemConditionalFunction) value, context);
    }

    @Override
    public LootItemConditionalFunction deserialize(JsonObject json, JsonDeserializationContext context) {
        LootItemCondition[] conditions = json.has("conditions") ? context.deserialize(json.get("conditions"), LootItemCondition[].class) : new LootItemCondition[0];
        return deserialize(json, context, conditions);
    }

    public abstract LootItemConditionalFunction deserialize(JsonObject json, JsonDeserializationContext context, LootItemCondition[] conditions);
}
