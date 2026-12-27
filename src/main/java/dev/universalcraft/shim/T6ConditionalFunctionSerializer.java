package dev.universalcraft.shim;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/**
 * Stands in for LootItemConditionalFunction.Serializer (removed in 1.20.5): reads and writes the function's
 * "conditions" and leaves the rest to the mod's subclass, as 1.20.1 did. Members under their 1.20.1 intermediary
 * names; the type parameter is not used in signatures so that they erase as the mods compiled against expect.
 */
@SuppressWarnings({"rawtypes", "unused"})
public abstract class T6ConditionalFunctionSerializer<T extends LootItemConditionalFunction> implements T6LootSerializer {
    public T6ConditionalFunctionSerializer() {
    }

    /** serialize(JsonObject, LootItemConditionalFunction, JsonSerializationContext) */
    public void method_529(JsonObject json, LootItemConditionalFunction function, JsonSerializationContext context) {
        LootItemCondition[] conditions = T6ConditionalFunction.conditionsOf(function);
        if (conditions.length > 0) json.add("conditions", context.serialize(conditions));
    }

    /** serialize(JsonObject, Object, JsonSerializationContext) */
    @Override
    public void method_516(JsonObject json, Object value, JsonSerializationContext context) {
        method_529(json, (LootItemConditionalFunction) value, context);
    }

    /** deserialize(JsonObject, JsonDeserializationContext): reads "conditions", then the rest. */
    public LootItemConditionalFunction method_528(JsonObject json, JsonDeserializationContext context) {
        LootItemCondition[] conditions = json.has("conditions") ? context.deserialize(json.get("conditions"), LootItemCondition[].class) : new LootItemCondition[0];
        return method_530(json, context, conditions);
    }

    @Override
    public Object method_517(JsonObject json, JsonDeserializationContext context) {
        return method_528(json, context);
    }

    /** deserialize(JsonObject, JsonDeserializationContext, LootItemCondition[]) */
    public abstract LootItemConditionalFunction method_530(JsonObject json, JsonDeserializationContext context, LootItemCondition[] conditions);
}
