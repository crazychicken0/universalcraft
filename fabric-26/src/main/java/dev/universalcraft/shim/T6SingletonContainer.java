package dev.universalcraft.shim;

import com.mojang.datafixers.Products;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.storage.loot.entries.SingleEntryContainerBase;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctions;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import java.util.List;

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

    /** Old mod constructors still pass condition and function lists after this superclass moved in 26.4. */
    protected T6SingletonContainer(int weight, int quality, List<LootItemCondition> conditions,
                                   List<LootItemFunction> functions) {
        this(weight, quality, conditions.toArray(LootItemCondition[]::new), functions.toArray(LootItemFunction[]::new));
    }

    /** The old four common loot codec fields, still linked by converted subclasses through this superclass. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static Products.P4 singletonFields(RecordCodecBuilder.Instance instance) {
        return instance.group(
                Codec.INT.optionalFieldOf("weight", 1).forGetter(entry -> ((T6SingletonContainer) entry).universalcraft$weight()),
                Codec.INT.optionalFieldOf("quality", 0).forGetter(entry -> ((T6SingletonContainer) entry).universalcraft$quality()),
                LootItemCondition.DIRECT_CODEC.listOf().optionalFieldOf("conditions", List.of())
                        .forGetter(entry -> List.of(((T6SingletonContainer) entry).universalcraft$conditions())),
                LootItemFunctions.DIRECT_CODEC.listOf().optionalFieldOf("functions", List.of())
                        .forGetter(entry -> List.of(((T6SingletonContainer) entry).universalcraft$functions())));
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
