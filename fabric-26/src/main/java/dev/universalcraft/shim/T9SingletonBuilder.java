package dev.universalcraft.shim;

import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.entries.UniformContainerBase;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/**
 * Stands in on 26.4 for LootPoolSingletonContainer.Builder (class rule in tinkers9-26.rules): the builder
 * simpleBuilder gives, with weight and quality as before. The game's builder now keeps one condition and one
 * function (each the game's all-of / sequence of what was added); the entry is handed them as one-element arrays,
 * which T6SingletonContainer turns back into the same single condition and function.
 */
public final class T9SingletonBuilder extends UniformContainerBase.Builder<T9SingletonBuilder> {
    private final T9EntryConstructor constructor;

    public T9SingletonBuilder(T9EntryConstructor constructor) {
        this.constructor = constructor;
    }

    @Override
    protected T9SingletonBuilder getThis() {
        return this;
    }

    @Override
    public LootPoolEntryContainer build() {
        LootItemCondition[] conditions = getCondition().map(h -> new LootItemCondition[] {h.value()}).orElse(new LootItemCondition[0]);
        LootItemFunction[] functions = getModifier().map(h -> new LootItemFunction[] {h.value()}).orElse(new LootItemFunction[0]);
        return constructor.build(weight, quality, conditions, functions);
    }
}