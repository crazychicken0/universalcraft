package dev.universalcraft.shim;

import com.mojang.serialization.MapCodec;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryType;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctions;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;

import java.util.List;
import java.util.function.BiFunction;

/** tinkers6's loot shims for 1.21.10 (rules in tinkers6.rules); fabric-26 has its own copy. */
public final class T6Loot {
    private T6Loot() {
    }

    /** new LootItemConditionType(Serializer): the type of the codec reading through the serializer. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static LootItemConditionType conditionType(T6LootSerializer serializer) {
        return new LootItemConditionType((MapCodec<? extends LootItemCondition>) (MapCodec) new T6LootCodec(serializer));
    }

    /** new LootItemFunctionType(Serializer) */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static LootItemFunctionType functionType(T6LootSerializer serializer) {
        return new LootItemFunctionType((MapCodec<? extends LootItemFunction>) (MapCodec) new T6LootCodec(serializer));
    }

    /** new LootPoolEntryType(Serializer) */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static LootPoolEntryType entryType(T6LootSerializer serializer) {
        return new LootPoolEntryType((MapCodec<? extends LootPoolEntryContainer>) (MapCodec) new T6LootCodec(serializer));
    }

    /** LootContext.getParamOrNull, now getOptionalParameter. */
    public static Object paramOrNull(LootContext context, ContextKey<?> key) {
        return context.getOptionalParameter(key);
    }

    /** LootItemFunctions.compose(BiFunction...), now taking a list. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static BiFunction compose(BiFunction[] functions) {
        return LootItemFunctions.compose((List) List.of(functions));
    }
}
