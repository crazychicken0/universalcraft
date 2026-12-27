package dev.universalcraft.shim;

import net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.List;

/**
 * What mods' single loot entries extend instead of LootPoolSingletonContainer ("extend" rule): its 1.20.1 constructor
 * took arrays of conditions and functions, handed on here as the lists the game takes now. Weight, quality and the
 * arrays are kept for the Gson serializer (T6SingletonSerializer).
 */
public abstract class T6SingletonContainer extends LootPoolSingletonContainer {
    private final int universalcraft$weight;
    private final int universalcraft$quality;
    private final LootItemCondition[] universalcraft$conditions;
    private final LootItemFunction[] universalcraft$functions;

    protected T6SingletonContainer(int weight, int quality, LootItemCondition[] conditions, LootItemFunction[] functions) {
        super(weight, quality, List.of(conditions), List.of(functions));
        this.universalcraft$weight = weight;
        this.universalcraft$quality = quality;
        this.universalcraft$conditions = conditions.clone();
        this.universalcraft$functions = functions.clone();
    }

    public final int universalcraft$weight() {
        return universalcraft$weight;
    }

    public final int universalcraft$quality() {
        return universalcraft$quality;
    }

    public final LootItemCondition[] universalcraft$conditions() {
        return universalcraft$conditions.clone();
    }

    public final LootItemFunction[] universalcraft$functions() {
        return universalcraft$functions.clone();
    }

    static T6SingletonContainer of(Object entry) {
        if (entry instanceof T6SingletonContainer c) return c;
        throw new IllegalArgumentException("Not a converted mod's loot entry: " + entry);
    }
}
