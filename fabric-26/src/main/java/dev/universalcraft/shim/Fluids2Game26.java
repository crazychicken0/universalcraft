package dev.universalcraft.shim;

import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.DimensionType;

/** fluids2's 26.4-only calls (fluids2-26.rules). */
public final class Fluids2Game26 {
    private Fluids2Game26() { }

    /**
     * 1.20.1's DimensionType.ultraWarm: whether water evaporates in the dimension. 26.4 keeps that as the
     * water_evaporates environment attribute; this is the dimension type's own value (the attribute's default with the
     * dimension's modifier), which is where the game's nether sets it. Biome-level overrides, which 1.20.1 did not
     * have, are not seen here.
     */
    public static boolean ultraWarm(DimensionType type) {
        return type.attributes().applyModifier(EnvironmentAttributes.WATER_EVAPORATES, EnvironmentAttributes.WATER_EVAPORATES.defaultValue());
    }

    /** 1.20.1's (and 1.21.10's) BlockStateBase.blocksMotion: solid, and neither a cobweb nor a bamboo sapling. */
    public static boolean blocksMotion(BlockBehaviour.BlockStateBase state) {
        Block block = state.getBlock();
        return block != Blocks.COBWEB && block != Blocks.BAMBOO_SAPLING && state.isSolid();
    }

    /** {@link #blocksMotion} called on a BlockState. */
    public static boolean stateBlocksMotion(BlockState state) {
        return blocksMotion(state);
    }
}
