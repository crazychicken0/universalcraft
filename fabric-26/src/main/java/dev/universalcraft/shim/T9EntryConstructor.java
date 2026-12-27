package dev.universalcraft.shim;

import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/**
 * Stands in on 26.4 for LootPoolSingletonContainer.EntryConstructor (class rule in tinkers9-26.rules), the lambda
 * mods hand simpleBuilder: weight, quality and the 1.20.1 arrays of conditions and functions make the entry.
 */
@FunctionalInterface
public interface T9EntryConstructor {
    T6SingletonContainer build(int weight, int quality, LootItemCondition[] conditions, LootItemFunction[] functions);
}