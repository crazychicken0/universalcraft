package dev.universalcraft.shim;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JsonOps;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.List;
import java.util.Optional;

/**
 * 1.20.1's ContextAwarePredicate (class_5258): a list of loot conditions that must all hold. Members have their
 * intermediary names. Trigger instances hand {@link #game()} to the game, which tests it before the mod's own test.
 */
public class T20Predicate {
    /** ANY */
    public static final T20Predicate field_24388 = new T20Predicate(new LootItemCondition[0]);

    public static final T20Predicate ANY = field_24388;

    public JsonElement toJson(T20SerializationContext context) {
        return method_27804(context);
    }

    public static JsonElement toJson(T20Predicate[] predicates, T20SerializationContext context) {
        return method_27808(predicates, context);
    }

    private final LootItemCondition[] conditions;

    T20Predicate(LootItemCondition[] conditions) {
        this.conditions = conditions;
    }

    /** create */
    public static T20Predicate method_27973(LootItemCondition... conditions) {
        return new T20Predicate(conditions.clone());
    }

    /** matches */
    public boolean method_27806(LootContext context) {
        for (LootItemCondition condition : conditions) {
            if (!condition.test(context)) return false;
        }
        return true;
    }

    /** toJson */
    public JsonElement method_27804(T20SerializationContext context) {
        return conditions.length == 0 ? com.google.gson.JsonNull.INSTANCE : T20SerializationContext.encode(conditions);
    }

    /** toJson of an array */
    public static JsonElement method_27808(T20Predicate[] predicates, T20SerializationContext context) {
        if (predicates.length == 0) return com.google.gson.JsonNull.INSTANCE;
        JsonArray array = new JsonArray();
        for (T20Predicate predicate : predicates) array.add(predicate.method_27804(context));
        return array;
    }

    /** What the game's SimpleInstance.player() returns: empty for ANY. The type inside differs between versions. */
    @SuppressWarnings("rawtypes")
    Optional game() {
        return conditions.length == 0 ? Optional.empty() : T20Players.wrap(conditions);
    }

    /**
     * The "player" entry of an old trigger's conditions: absent, a list of loot conditions, or an entity predicate
     * (which 1.20.1 wrapped into one entity_properties condition). Anything unreadable fails the advancement.
     */
    static <T> T20Predicate parse(JsonElement json, DynamicOps<T> ops) {
        if (json == null || json.isJsonNull()) return field_24388;
        JsonElement list = json;
        if (json.isJsonObject()) {
            JsonObject entity = new JsonObject();
            entity.addProperty("condition", "minecraft:entity_properties");
            entity.addProperty("entity", "this");
            entity.add("predicate", json);
            JsonArray array = new JsonArray();
            array.add(entity);
            list = array;
        }
        T converted = new Dynamic<>(JsonOps.INSTANCE, T20Players.upgrade(list)).convert(ops).getValue();
        List<LootItemCondition> parsed = LootItemCondition.DIRECT_CODEC.listOf().parse(ops, converted)
                .getOrThrow(message -> new JsonParseException("Invalid player predicate: " + message));
        return new T20Predicate(parsed.toArray(new LootItemCondition[0]));
    }
}
