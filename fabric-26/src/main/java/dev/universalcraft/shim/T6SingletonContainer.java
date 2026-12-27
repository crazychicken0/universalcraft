package dev.universalcraft.shim;

import net.minecraft.world.level.storage.loot.entries.SingleEntryContainerBase;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/**
 * Stands in for LootPoolSingletonContainer on 26.4, where SingleEntryContainerBase took its place (class rule).
 * The 1.20.1 constructor's arrays become the one condition and one function the game holds (T6LootGame); they are
 * kept for the Gson serializer. Mods' getType becomes codec() (name rule), and createItemStack is the same.
 */
public abstract class T6SingletonContainer extends SingleEntryContainerBase {
    private final int universalcraft$weight;
    private final int universalcraft$quality;
    private final LootItemCondition[] universalcraft$conditions;
    private final LootItemFunction[] universalcraft$functions;

    protected T6SingletonContainer(int weight, int quality, LootItemCondition[] conditions, LootItemFunction[] functions) {
        super(weight, quality, T6LootGame.condition(conditions), T6LootGame.function(functions));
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
