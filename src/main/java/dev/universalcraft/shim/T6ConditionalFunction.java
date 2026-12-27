package dev.universalcraft.shim;

import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.List;

/**
 * What mods' loot functions extend instead of LootItemConditionalFunction ("extend" rule): its 1.20.1 constructor
 * took an array of conditions, which this one hands on as the list the game takes now. The array is kept for the
 * Gson serializer (T6ConditionalFunctionSerializer), which writes it back as "conditions".
 */
public abstract class T6ConditionalFunction extends LootItemConditionalFunction {
    private final LootItemCondition[] universalcraft$conditions;

    protected T6ConditionalFunction(LootItemCondition[] predicates) {
        super(List.of(predicates));
        this.universalcraft$conditions = predicates.clone();
    }

    public final LootItemCondition[] universalcraft$conditions() {
        return universalcraft$conditions.clone();
    }

    /** The conditions of a converted mod's function, for writing it (its serializer only writes its own functions). */
    public static LootItemCondition[] conditionsOf(LootItemConditionalFunction function) {
        if (function instanceof T6ConditionalFunction f) return f.universalcraft$conditions();
        throw new IllegalArgumentException("Not a converted mod's loot function: " + function);
    }
}
