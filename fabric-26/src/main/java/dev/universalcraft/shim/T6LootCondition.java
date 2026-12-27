package dev.universalcraft.shim;

import net.minecraft.util.context.ContextKey;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.Set;

/**
 * What mods' loot conditions implement instead of LootItemCondition on 26.4 ("implement" rule). 1.20.1 had neither
 * validate nor constantValue to implement: validate checked the context parameters the condition said it used
 * (getReferencedContextParams, empty unless overridden), and a condition was never taken for a constant, which
 * constantValue's null says.
 */
public interface T6LootCondition extends LootItemCondition {
    default Set<ContextKey<?>> getReferencedContextParams() {
        return Set.of();
    }

    @Override
    default void validate(ValidationContext context) {
        T6LootGame.checkParams(context, getReferencedContextParams());
    }

    @Override
    default Boolean constantValue(LootItemCondition.ConstantConditionEvaluationContext context) {
        return null;
    }
}
