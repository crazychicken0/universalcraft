package dev.universalcraft.forge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GlazedTerracottaBlock;
import net.minecraft.world.level.block.IceBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.common.PlantType;

/**
 * Forge's plant and soil hooks (tinkers14): Block.canSustainPlant, BlockState.canSustainPlant and IPlantable, which
 * Forge's BushBlock.canSurvive asked instead of mayPlaceOn. Mixins: dev.universalcraft.forge.mixin14.
 *
 * <p>The game's own plants on the game's own soil keep the game's answer: Forge's path is taken only where a converted
 * mod's block is involved, as the soil overriding canSustainPlant or as the plant overriding getPlantType or getPlant.
 */
public final class T14Plants {
    private T14Plants() { }

    /** Added to every block: Forge's hook, with Forge's default answer. */
    public interface Soil {
        boolean canSustainPlant(BlockState state, BlockGetter level, BlockPos pos, Direction facing, IPlantable plantable);
    }

    /** Added to every block state: forwards to its block. */
    public interface SoilState {
        boolean canSustainPlant(BlockGetter level, BlockPos pos, Direction facing, IPlantable plantable);
    }

    /** VegetationBlock.mayPlaceOn, which is protected. */
    public interface Plant {
        boolean universalcraft$mayPlaceOn(BlockState soil, BlockGetter level, BlockPos pos);
    }

    /** Whether Forge's path decides for this plant at this place (see the class comment). */
    public static boolean forgeDecides(VegetationBlock plant, BlockState soil) {
        return ForgeItemHooks.overrides(soil.getBlock(), "canSustainPlant", BlockState.class, BlockGetter.class, BlockPos.class, Direction.class, IPlantable.class)
                || ForgeItemHooks.overrides(plant.getClass(), VegetationBlock.class, "getPlantType", BlockGetter.class, BlockPos.class)
                || ForgeItemHooks.overrides(plant.getClass(), VegetationBlock.class, "getPlant", BlockGetter.class, BlockPos.class);
    }

    /** Forge's BushBlock.canSurvive, for the plant's own state (other states take the game's path, as in Forge). */
    public static boolean canSurvive(VegetationBlock plant, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return ((SoilState) (Object) level.getBlockState(below)).canSustainPlant(level, below, Direction.UP, (IPlantable) plant);
    }

    /** Forge 1.20.1's default Block.canSustainPlant, as its bytecode has it (is(Block) written as getBlock() ==, the same test, which also ports to 26.4). */
    public static boolean defaultSustains(Block self, BlockState state, BlockGetter level, BlockPos pos, Direction facing, IPlantable plantable) {
        BlockPos at = pos.relative(facing);
        BlockState plant = plantable.getPlant(level, at);
        PlantType type = plantable.getPlantType(level, at);
        if (plant.getBlock() == Blocks.CACTUS) return state.getBlock() == Blocks.CACTUS || state.is(BlockTags.SAND);
        if (plant.getBlock() == Blocks.SUGAR_CANE && self == Blocks.SUGAR_CANE) return true;
        if (plantable instanceof Plant p && p.universalcraft$mayPlaceOn(state, level, pos)) return true;
        if (PlantType.DESERT.equals(type)) return state.is(BlockTags.SAND) || self == Blocks.TERRACOTTA || self instanceof GlazedTerracottaBlock;
        if (PlantType.NETHER.equals(type)) return self == Blocks.SOUL_SAND;
        if (PlantType.CROP.equals(type)) return state.getBlock() == Blocks.FARMLAND;
        if (PlantType.CAVE.equals(type)) return state.isFaceSturdy(level, pos, Direction.UP);
        if (PlantType.PLAINS.equals(type)) return state.is(BlockTags.DIRT) || self == Blocks.FARMLAND;
        if (PlantType.WATER.equals(type)) {
            return (state.getBlock() == Blocks.WATER || state.getBlock() instanceof IceBlock) && level.getFluidState(at).isEmpty();
        }
        if (PlantType.BEACH.equals(type)) {
            boolean beach = state.is(BlockTags.DIRT) || state.is(BlockTags.SAND);
            boolean water = false;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos side = pos.relative(d);
                water = level.getBlockState(side).getBlock() == Blocks.FROSTED_ICE || level.getFluidState(side).is(FluidTags.WATER);
                if (water) break;
            }
            return beach && water;
        }
        return false;
    }
}
