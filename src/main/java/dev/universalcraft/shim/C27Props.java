package dev.universalcraft.shim;

import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Properties of blocks and food as old mods set them up. */
public final class C27Props {
    private C27Props() {
    }

    /**
     * BlockBehaviour.Properties.copy of 1.20.1. A crop's map colour now depends on its age property, which a mod's own
     * crop with another age range does not have: a block with an age gets the plain colour of its first state.
     */
    public static BlockBehaviour.Properties copy(BlockBehaviour source) {
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.ofFullCopy(source);
        if (source instanceof net.minecraft.world.level.block.Block block
                && block.getStateDefinition().getProperty("age") != null) {
            properties.mapColor(block.defaultMapColor());
        }
        return properties;
    }

    private static final java.util.Set<FoodProperties.Builder> MEAT_BUILDERS =
            java.util.Collections.synchronizedSet(java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>()));
    /** By identity: food properties are records, and an equal one of the game's must not count as meat. */
    private static final java.util.Set<FoodProperties> MEAT =
            java.util.Collections.synchronizedSet(java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>()));

    /**
     * FoodProperties.Builder.meat(): what wolves eat is an item tag now, and tags are data, so the food built from this
     * builder is remembered and the wolf accepts it (screens33's S33FoodBuilderMixin and S33WolfMixin).
     */
    public static FoodProperties.Builder meat(FoodProperties.Builder builder) {
        MEAT_BUILDERS.add(builder);
        return builder;
    }

    public static void built(FoodProperties.Builder builder, FoodProperties food) {
        if (MEAT_BUILDERS.contains(builder)) MEAT.add(food);
    }

    public static boolean isMeat(FoodProperties food) {
        return food != null && MEAT.contains(food);
    }
}