package dev.universalcraft.shim;

import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/** LootItemCondition as mods up to 1.21.1 implement it: it is never taken for constant, and is not validated. */
public interface NeoLootCondition extends LootItemCondition {
    @Override
    default void validate(ValidationContext context) { }

    @Override
    default Boolean constantValue(ConstantConditionEvaluationContext context) {
        return null;
    }
}
