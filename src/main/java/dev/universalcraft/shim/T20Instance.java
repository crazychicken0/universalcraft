package dev.universalcraft.shim;

import com.google.gson.JsonObject;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;

/** 1.20.1's AbstractCriterionTriggerInstance (class_195), which the game now asks only for its player predicate. */
public class T20Instance implements SimpleCriterionTrigger.SimpleInstance {
    private final ResourceLocation criterion;
    private final T20Predicate predicate;

    public T20Instance(ResourceLocation criterion, T20Predicate predicate) {
        this.criterion = criterion;
        this.predicate = predicate;
    }

    /** getCriterion */
    public ResourceLocation method_806() {
        return getCriterion();
    }

    public ResourceLocation getCriterion() {
        return criterion;
    }

    /** getPlayerPredicate */
    public T20Predicate method_27790() {
        return getPlayerPredicate();
    }

    public T20Predicate getPlayerPredicate() {
        return predicate;
    }

    /** serializeToJson: a mod overrides this name up to 1.21.10, the next on 26.4 */
    public JsonObject method_807(T20SerializationContext context) {
        return serializeToJson(context);
    }

    public JsonObject serializeToJson(T20SerializationContext context) {
        JsonObject json = new JsonObject();
        if (predicate != T20Predicate.field_24388) json.add("player", predicate.method_27804(context));
        return json;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Override
    public Optional player() {
        return predicate.game();
    }

    @Override
    public String toString() {
        return "AbstractCriterionInstance{criterion=" + criterion + "}";
    }
}
