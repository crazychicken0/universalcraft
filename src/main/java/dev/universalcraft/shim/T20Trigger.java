package dev.universalcraft.shim;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JsonOps;
import net.minecraft.advancements.CriterionTriggerInstance;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;

/**
 * What a mod's 1.20.1 SimpleCriterionTrigger subclass extends instead. The game reads trigger instances with a codec;
 * this one hands the old "conditions" object to the mod's createInstance, as 1.20.1 did. trigger() is the game's own.
 */
public abstract class T20Trigger extends SimpleCriterionTrigger<T20Instance> {
    private Codec<T20Instance> codec;

    // A mod overrides one of each pair: the intermediary name up to 1.21.10, Mojang's on 26.4.

    public ResourceLocation method_794() {
        return getId();
    }

    public ResourceLocation getId() {
        return method_794();
    }

    protected T20Instance method_27854(JsonObject json, T20Predicate player, T20DeserializationContext context) {
        return createInstance(json, player, context);
    }

    protected T20Instance createInstance(JsonObject json, T20Predicate player, T20DeserializationContext context) {
        return method_27854(json, player, context);
    }

    public T20Instance createInstance(JsonObject json, T20DeserializationContext context) {
        return method_27853(json, context);
    }

    /** createInstance(json, context), as SimpleCriterionTrigger's own */
    public T20Instance method_27853(JsonObject json, T20DeserializationContext context) {
        return method_27854(json, T20Predicate.parse(json.get("player"), JsonOps.INSTANCE), context);
    }

    /** createInstance(json, context), as CriterionTrigger's */
    public CriterionTriggerInstance method_795(JsonObject json, T20DeserializationContext context) {
        return method_27853(json, context);
    }

    @Override
    public Codec<T20Instance> codec() {
        if (codec == null) codec = Codec.PASSTHROUGH.comapFlatMap(this::read,
                instance -> new Dynamic<>(JsonOps.INSTANCE, (JsonElement) instance.method_807(T20SerializationContext.field_24420)));
        return codec;
    }

    private <T> DataResult<T20Instance> read(Dynamic<T> dynamic) {
        JsonElement value = dynamic.convert(JsonOps.INSTANCE).getValue();
        JsonObject json = value.isJsonObject() ? value.getAsJsonObject() : new JsonObject();
        try {
            // the player predicate is read with the codec's own ops, which know the registries
            T20Predicate player = T20Predicate.parse(json.get("player"), dynamic.getOps());
            return DataResult.success(method_27854(json, player, new T20DeserializationContext()));
        } catch (RuntimeException e) {
            return DataResult.error(() -> "Trigger " + method_794() + ": " + e.getMessage());
        }
    }
}
