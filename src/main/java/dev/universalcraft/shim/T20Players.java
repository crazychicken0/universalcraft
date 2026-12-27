package dev.universalcraft.shim;

import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.Optional;

/** The game's player predicate for a list of conditions (1.21.10). fabric-26 has its own class of this name. */
final class T20Players {
    private T20Players() {
    }

    /** 1.20.1's loot condition JSON in this game's shape (tinkers21: item predicates changed). */
    static com.google.gson.JsonElement upgrade(com.google.gson.JsonElement conditions) {
        return dev.universalcraft.core.T21Data.translate("loot_table", conditions, "1.20.1", "1.21.10");
    }

    @SuppressWarnings("rawtypes")
    static Optional wrap(LootItemCondition[] conditions) {
        return Optional.of(ContextAwarePredicate.create(conditions));
    }
}
