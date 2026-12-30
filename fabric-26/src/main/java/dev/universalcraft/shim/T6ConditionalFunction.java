package dev.universalcraft.shim;

import com.mojang.datafixers.Products;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 * What mods' loot functions extend instead of LootItemConditionalFunction on 26.4 ("extend" rule): the 1.20.1
 * constructor took an array of conditions, held here as the one condition 26.4 takes (T6LootGame.condition).
 * validateCustom does what 1.20.1's validate did beyond the conditions, which the game still validates itself.
 */
public abstract class T6ConditionalFunction extends LootItemConditionalFunction {
    private final LootItemCondition[] universalcraft$conditions;

    protected T6ConditionalFunction(LootItemCondition[] predicates) {
        super(T6LootGame.condition(predicates));
        this.universalcraft$conditions = predicates.clone();
    }

    /** A 1.21.1 mod still supplies its conditional-function predicates as a list. */
    protected T6ConditionalFunction(List<LootItemCondition> predicates) {
        this(predicates.toArray(LootItemCondition[]::new));
    }

    public final LootItemCondition[] universalcraft$conditions() {
        return universalcraft$conditions.clone();
    }

    public final List<LootItemCondition> universalcraft$conditionsList() {
        return List.copyOf(Arrays.asList(universalcraft$conditions.clone()));
    }

    /** 1.21.1's common codec field, translated from 26.4's optional single-holder field. */
    public static <T extends T6ConditionalFunction> Products.P1<RecordCodecBuilder.Mu<T>, List<LootItemCondition>> legacyCommonFields(
            RecordCodecBuilder.Instance<T> instance) {
        return instance.group(LootItemCondition.DIRECT_CODEC.listOf().optionalFieldOf("conditions", List.of())
                .forGetter(T6ConditionalFunction::universalcraft$conditionsList));
    }

    /** 1.20.1's LootContextUser.getReferencedContextParams, which mods override. */
    public Set<ContextKey<?>> getReferencedContextParams() {
        return Set.of();
    }

    @Override
    protected void validateCustom(ValidationContext context) {
        T6LootGame.checkParams(context, getReferencedContextParams());
    }

    public static LootItemCondition[] conditionsOf(LootItemConditionalFunction function) {
        if (function instanceof T6ConditionalFunction f) return f.universalcraft$conditions();
        throw new IllegalArgumentException("Not a converted mod's loot function: " + function);
    }
}
