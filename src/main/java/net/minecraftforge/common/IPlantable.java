package net.minecraftforge.common;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Forge's plant, asked by the soil below it whether it may grow there (Block.canSustainPlant). Every
 * VegetationBlock (Forge's BushBlock) is one (dev.universalcraft.forge.mixin14.T14VegetationMixin).
 */
public interface IPlantable {
    /** Forge's default: by the kind of block, as 1.20.1 knew them. */
    default PlantType getPlantType(BlockGetter level, BlockPos pos) {
        Object self = this;
        if (self instanceof CropBlock || self == Blocks.PITCHER_CROP) return PlantType.CROP;
        if (self instanceof SaplingBlock || self instanceof FlowerBlock) return PlantType.PLAINS;
        if (self == Blocks.DEAD_BUSH) return PlantType.DESERT;
        if (self == Blocks.LILY_PAD) return PlantType.WATER;
        if (self == Blocks.RED_MUSHROOM || self == Blocks.BROWN_MUSHROOM) return PlantType.CAVE;
        if (self == Blocks.NETHER_WART) return PlantType.NETHER;
        return PlantType.PLAINS;
    }

    BlockState getPlant(BlockGetter level, BlockPos pos);

    /** For code that has a block: the state of the plant there if it is this block, else its default state. */
    static BlockState plantOf(Block block, BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() == block ? state : block.defaultBlockState();
    }
}
