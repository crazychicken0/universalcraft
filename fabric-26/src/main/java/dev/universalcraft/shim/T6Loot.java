package dev.universalcraft.shim;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.util.context.ContextKeySet;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;

import java.util.NoSuchElementException;
import java.util.function.BiFunction;
import java.util.function.Consumer;

/** tinkers6's loot shims for 26.4 (rules in tinkers6-26.rules). */
public final class T6Loot {
    private T6Loot() {
    }

    /**
     * new LootItemConditionType/LootItemFunctionType/LootPoolEntryType(Serializer): on 26.4 those registries hold the
     * codec itself, which the three types became (class rules).
     */
    public static MapCodec<?> lootCodec(T6LootSerializer<?> serializer) {
        return new T6LootCodec(serializer);
    }

    /** LootContext.getParamOrNull */
    public static Object paramOrNull(LootContext context, ContextKey<?> key) {
        return context.getOptional(key);
    }

    /** LootContext.getParam, which threw when the parameter was missing. */
    public static Object param(LootContext context, ContextKey<?> key) {
        Object value = context.getOptional(key);
        if (value == null) throw new NoSuchElementException(key.name().toString());
        return value;
    }

    /** LootContextParamSets.get(id): parameter sets are a registry on 26.4. Null when unknown, as in 1.20.1. */
    public static ContextKeySet paramSet(Identifier id) {
        return BuiltInRegistries.CONTEXT_KEY_SET.getValue(id);
    }

    /** LootContextParamSets.getKey(set): null when the set is not registered, as in 1.20.1. */
    public static Identifier paramSetKey(ContextKeySet set) {
        return BuiltInRegistries.CONTEXT_KEY_SET.getKey(set);
    }

    /** LootItemFunctions.compose(BiFunction...) as 1.20.1 had it: each function in turn, the identity for none. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static BiFunction compose(BiFunction[] functions) {
        BiFunction<ItemStack, LootContext, ItemStack>[] all = functions.clone();
        if (all.length == 0) return (stack, context) -> stack;
        if (all.length == 1) return all[0];
        return (BiFunction<ItemStack, LootContext, ItemStack>) (stack, context) -> {
            for (BiFunction<ItemStack, LootContext, ItemStack> f : all) stack = f.apply(stack, context);
            return stack;
        };
    }

    /** LootItemFunction.decorate(BiFunction, Consumer, LootContext): the consumer given each stack after the function. */
    public static Consumer<ItemStack> decorate(BiFunction<ItemStack, LootContext, ItemStack> function, Consumer<ItemStack> consumer, LootContext context) {
        return stack -> consumer.accept(function.apply(stack, context));
    }
}
