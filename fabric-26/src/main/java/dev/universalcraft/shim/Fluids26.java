package dev.universalcraft.shim;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;

/**
 * The fluid calls of 1.20.1 to 1.21.10 that 26.4 changed (fluids26-26.rules). 26.4's own flowing fluids are one object
 * each, with SOURCE and LEVEL on their states; Forge's are two (see ForgeFlowingFluid), which these calls reach through
 * the methods ForgeFlowingFluid overrides.
 */
public final class Fluids26 {
    private Fluids26() { }

    /** Fluid.is(tag), which 26.4 keeps only on the fluid's holder. */
    public static boolean isTagged(Fluid fluid, TagKey<Fluid> tag) {
        return fluid.builtInRegistryHolder().is(tag);
    }

    /** Fluid.getBucket() as an item: 26.4 gives the bucket's registry key. */
    public static Item bucketItem(ResourceKey<Item> key) {
        return BuiltInRegistries.ITEM.getValue(key);
    }

    /** A mod's getBucket() override, for 26.4, which asks for the bucket's key. */
    public static ResourceKey<Item> bucketKey(Item item) {
        return BuiltInRegistries.ITEM.getResourceKey(item == null ? Items.AIR : item)
                .orElseGet(() -> BuiltInRegistries.ITEM.getResourceKey(Items.AIR).orElseThrow());
    }

    /**
     * FlowingFluid.getSource(falling). A Forge fluid keeps its falling flag; the game's own sources have none on 26.4,
     * so for them the flag is dropped (1.21.10 drew a falling source no differently).
     */
    public static FluidState sourceState(FlowingFluid fluid, boolean falling) {
        if (fluid instanceof Fluids3Flowing pair) return pair.getSource(falling);
        return fluid.getSource();
    }

    /**
     * FlowingFluid.getFlowing(amount, falling). A Forge fluid keeps both; the game's own fluids are falling on 26.4
     * exactly when the amount is 8, which is how 1.21.10's game made them (8 and falling from above, less and not
     * falling to the side), so only a mod asking for another pair gets 26.4's nearest.
     */
    public static FluidState flowingState(FlowingFluid fluid, int amount, boolean falling) {
        if (fluid instanceof Fluids3Flowing pair) return pair.getFlowing(amount, falling);
        return fluid.getFlowing(amount);
    }

    /** FlowingFluid.getSource() as a fluid: the source state's fluid (Fluids.WATER itself for water on 26.4). */
    public static Fluid sourceFluid(FlowingFluid fluid) {
        return fluid.getSource().getType();
    }

    /** FlowingFluid.getFlowing() as a fluid: a flowing state's fluid (Fluids.WATER itself for water on 26.4). */
    public static Fluid flowingFluid(FlowingFluid fluid) {
        return fluid.getFlowing(1).getType();
    }

    /** 1.21.10's FlowingFluid.FALLING, which Forge fluids still have on 26.4. */
    public static BooleanProperty falling() {
        return Fluids3Flowing.FALLING;
    }

    /** A fluid where 26.4 takes a fluid state: its default state, as 1.21.10's game meant by the bare fluid. */
    public static FluidState stateOf(Fluid fluid) {
        return fluid.defaultFluidState();
    }

    /** A fluid state where old code takes a fluid. */
    public static Fluid typeOf(FluidState state) {
        return state.getType();
    }
}
