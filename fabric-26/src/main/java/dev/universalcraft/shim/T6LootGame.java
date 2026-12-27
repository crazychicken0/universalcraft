package dev.universalcraft.shim;

import com.mojang.serialization.Codec;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.level.storage.loot.LootContextUser;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntries;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctions;
import net.minecraft.world.level.storage.loot.functions.SequenceFunction;
import net.minecraft.world.level.storage.loot.predicates.AllOfCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * What the loot shims ask of the game, for 26.4. Here a function or entry has at most one condition and one function,
 * held directly; several of 1.20.1's become one all_of condition or one sequence function, which test and apply them
 * in the same order (1.20.1 also tested all conditions and applied all functions in order).
 */
public final class T6LootGame {
    private T6LootGame() {
    }

    public static Codec<?> codecFor(Type type) {
        if (type == LootItemCondition.class) return LootItemCondition.DIRECT_CODEC;
        if (type == LootItemFunction.class) return LootItemFunctions.DIRECT_CODEC;
        if (type == LootPoolEntryContainer.class) return LootPoolEntries.CODEC;
        return null;
    }

    public static Codec<?> codecForValue(Object value) {
        if (value instanceof LootItemCondition) return LootItemCondition.DIRECT_CODEC;
        if (value instanceof LootItemFunction) return LootItemFunctions.DIRECT_CODEC;
        if (value instanceof LootPoolEntryContainer) return LootPoolEntries.CODEC;
        return null;
    }

    /** 1.20.1's conditions of a function or entry, as the one condition 26.4 holds. */
    public static Optional<Holder<LootItemCondition>> condition(LootItemCondition[] conditions) {
        if (conditions.length == 0) return Optional.empty();
        if (conditions.length == 1) return Optional.of(Holder.direct(conditions[0]));
        List<Holder<LootItemCondition>> all = Arrays.stream(conditions).map(Holder::direct).toList();
        return Optional.of(Holder.direct(AllOfCondition.allOf(HolderSet.direct(all))));
    }

    /** 1.20.1's functions of an entry, as the one function 26.4 holds. */
    public static Optional<Holder<LootItemFunction>> function(LootItemFunction[] functions) {
        if (functions.length == 0) return Optional.empty();
        if (functions.length == 1) return Optional.of(Holder.direct(functions[0]));
        return Optional.of(Holder.direct(SequenceFunction.of(Arrays.stream(functions).map(Holder::direct).toList())));
    }

    /** 1.20.1's LootContextUser.validate: reports the parameters used that the table's parameter set does not give. */
    public static void checkParams(ValidationContext context, Set<ContextKey<?>> params) {
        if (params.isEmpty()) return;
        LootContextUser user = () -> params;
        user.validate(context);
    }
}
