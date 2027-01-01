package dev.universalcraft.shim;

import com.google.gson.JsonObject;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.advancements.CriterionTriggerInstance;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

/** tinkers20: the old trigger calls on the game's types. */
public final class T20Triggers {
    private T20Triggers() {
    }

    /** CriteriaTriggers.register(trigger): the id is the trigger's own. */
    @SuppressWarnings("rawtypes")
    public static CriterionTrigger register(CriterionTrigger trigger) {
        ResourceLocation id = getId(trigger);
        Registry.register(BuiltInRegistries.TRIGGER_TYPES, id, trigger);
        return trigger;
    }

    /** CriterionTrigger.getId */
    @SuppressWarnings("rawtypes")
    public static ResourceLocation getId(CriterionTrigger trigger) {
        if (trigger instanceof T20Trigger old) return old.method_794();
        ResourceLocation id = BuiltInRegistries.TRIGGER_TYPES.getKey(trigger);
        if (id == null) throw new IllegalStateException("UniversalCraft: no id for trigger " + trigger);
        return id;
    }

    /** CriterionTriggerInstance.getCriterion */
    public static ResourceLocation criterionId(CriterionTriggerInstance instance) {
        if (instance instanceof T20Instance old) return old.method_806();
        Class<?> owner = instance.getClass().getEnclosingClass();
        if (owner != null) {
            for (var entry : BuiltInRegistries.TRIGGER_TYPES.entrySet()) {
                if (instanceOwnedBy(instance.getClass(), entry.getValue())) return entry.getKey().location();
            }
        }
        throw new IllegalStateException("UniversalCraft: no registered trigger owns instance " + instance.getClass().getName());
    }

    static boolean instanceOwnedBy(Class<?> instanceType, Object trigger) {
        Class<?> owner = instanceType.getEnclosingClass();
        return owner != null && owner.isInstance(trigger);
    }

    /** CriterionTriggerInstance.serializeToJson */
    public static JsonObject serialize(CriterionTriggerInstance instance, T20SerializationContext context) {
        return old(instance).method_807(context);
    }

    /** new Criterion(instance) */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Criterion criterion(CriterionTriggerInstance instance) {
        ResourceLocation id = criterionId(instance);
        CriterionTrigger trigger = BuiltInRegistries.TRIGGER_TYPES.getValue(id);
        if (trigger == null) throw new IllegalStateException("UniversalCraft: trigger " + id + " is not registered");
        return new Criterion(trigger, instance);
    }

    private static T20Instance old(CriterionTriggerInstance instance) {
        if (instance instanceof T20Instance old) return old;
        throw new UnsupportedOperationException("UniversalCraft: cannot serialize trigger instance " + instance.getClass().getName());
    }
}
