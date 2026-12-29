package dev.universalcraft.shim;

import net.minecraft.core.Holder;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.entries.LootItem;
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
    private final ItemLike item;

    public T9SingletonBuilder(T9EntryConstructor constructor) {
        this.constructor = constructor;
        this.item = null;
    }

    public T9SingletonBuilder(ItemLike item) {
        this.constructor = null;
        this.item = item;
    }

    @Override
    protected T9SingletonBuilder getThis() {
        return this;
    }

    @Override
    public T9SingletonBuilder setWeight(int weight) {
        super.setWeight(weight);
        return this;
    }

    @Override
    public T9SingletonBuilder setQuality(int quality) {
        super.setQuality(quality);
        return this;
    }

    @Override
    public T9SingletonBuilder when(Holder<LootItemCondition> condition) {
        super.when(condition);
        return this;
    }

    public T9SingletonBuilder when(LootItemCondition condition) {
        return when(Holder.direct(condition));
    }

    public T9SingletonBuilder when(LootItemCondition.Builder condition) {
        return when(condition.build());
    }

    @Override
    public T9SingletonBuilder apply(Holder<LootItemFunction> modifier) {
        super.apply(modifier);
        return this;
    }

    public T9SingletonBuilder apply(LootItemFunction modifier) {
        return apply(Holder.direct(modifier));
    }

    public T9SingletonBuilder apply(LootItemFunction.Builder modifier) {
        return apply(modifier.build());
    }

    @Override
    public LootPoolEntryContainer build() {
        if (item != null) {
            var builder = LootItem.lootTableItem(item).setWeight(weight).setQuality(quality);
            getCondition().ifPresent(builder::when);
            getModifier().ifPresent(builder::apply);
            return builder.build();
        }
        LootItemCondition[] conditions = getCondition().map(h -> new LootItemCondition[] {h.value()}).orElse(new LootItemCondition[0]);
        LootItemFunction[] functions = getModifier().map(h -> new LootItemFunction[] {h.value()}).orElse(new LootItemFunction[0]);
        return constructor.build(weight, quality, conditions, functions);
    }
}
