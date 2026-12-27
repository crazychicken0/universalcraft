package dev.universalcraft.forge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.IPlantable;

/**
 * Forge's soil questions in CropBlock.getGrowthSpeed (delight41): a neighbouring block counts if it sustains the crop
 * (canSustainPlant), and three times as much if it is fertile (isFertile). Asked only of a converted mod's soil, which
 * overrides one of the two; the game's soils keep the game's answer. Mixins: dev.universalcraft.forge.mixin41.
 */
public final class D41Soil {
    private D41Soil() {
    }

    /** Added to every block: Forge's hook, with Forge's default answer. */
    public interface Fertile {
        boolean isFertile(BlockState state, BlockGetter level, BlockPos pos);
    }

    /** Added to every block state: forwards to its block. */
    public interface FertileState {
        boolean isFertile(BlockGetter level, BlockPos pos);
    }

    /** The neighbour the growth speed loop is looking at. */
    public static final ThreadLocal<BlockPos> AT = new ThreadLocal<>();

    public static boolean decides(BlockState soil) {
        Block block = soil.getBlock();
        return ForgeItemHooks.overrides(block, "canSustainPlant", BlockState.class, BlockGetter.class, BlockPos.class, Direction.class, IPlantable.class)
                || ForgeItemHooks.overrides(block, "isFertile", BlockState.class, BlockGetter.class, BlockPos.class);
    }

    public static boolean sustains(BlockState soil, Block crop, BlockGetter level) {
        return crop instanceof IPlantable plant && ((T14Plants.SoilState) (Object) soil).canSustainPlant(level, AT.get(), Direction.UP, plant);
    }

    public static boolean fertile(BlockState soil, BlockGetter level) {
        return ((FertileState) (Object) soil).isFertile(level, AT.get());
    }
}
