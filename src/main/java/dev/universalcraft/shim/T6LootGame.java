package dev.universalcraft.shim;

import com.mojang.serialization.Codec;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.level.storage.loot.LootContextUser;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntries;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctions;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;
import net.minecraft.world.level.storage.loot.providers.number.NumberProviders;

import java.lang.reflect.Type;
import java.util.Set;

/**
 * What the loot shims ask of the game that differs between targets (this copy for 1.21.10; fabric-26 has its own):
 * the codecs that read and write the conditions, functions and entries nested in a 1.20.1 Gson serializer's JSON.
 */
public final class T6LootGame {
    private T6LootGame() {
    }

    /** The game codec for a type a 1.20.1 loot Gson context could read or write, or null. Arrays are handled by the caller. */
    public static Codec<?> codecFor(Type type) {
        if (type == LootItemCondition.class) return LootItemCondition.DIRECT_CODEC;
        if (type == LootItemFunction.class) return LootItemFunctions.ROOT_CODEC;
        if (type == LootPoolEntryContainer.class) return LootPoolEntries.CODEC;
        if (type == NumberProvider.class) return NumberProviders.CODEC;
        return null;
    }

    /** Codec for a value's class, for writing. */
    public static Codec<?> codecForValue(Object value) {
        if (value instanceof LootItemCondition) return LootItemCondition.DIRECT_CODEC;
        if (value instanceof LootItemFunction) return LootItemFunctions.ROOT_CODEC;
        if (value instanceof LootPoolEntryContainer) return LootPoolEntries.CODEC;
        if (value instanceof NumberProvider) return NumberProviders.CODEC;
        return null;
    }

    /** 1.20.1's LootContextUser.validate: reports the parameters used that the table's parameter set does not give. */
    public static void checkParams(ValidationContext context, Set<ContextKey<?>> params) {
        if (params.isEmpty()) return;
        context.validateContextUsage(new LootContextUser() {
            @Override
            public Set<ContextKey<?>> getReferencedContextParams() {
                return params;
            }
        });
    }
}
