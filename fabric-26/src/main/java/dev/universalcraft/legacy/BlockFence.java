package dev.universalcraft.legacy;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;

public class BlockFence extends Block {
    public static final BooleanProperty field_176526_a = BlockStateProperties.NORTH;
    public static final BooleanProperty field_176525_b = BlockStateProperties.EAST;
    public static final BooleanProperty field_176527_M = BlockStateProperties.SOUTH;
    public static final BooleanProperty field_176528_N = BlockStateProperties.WEST;

    public BlockFence(Material material, MapColor color) {
        super(material, color);
        func_180632_j(field_176227_L.func_177621_b().setValue(field_176526_a, false).setValue(field_176525_b, false)
                .setValue(field_176527_M, false).setValue(field_176528_N, false));
    }

    @Override
    public BlockStateContainer func_180661_e() {
        return new BlockStateContainer(this, new Property<?>[] {field_176526_a, field_176525_b, field_176527_M, field_176528_N});
    }

    public boolean func_176524_e(BlockGetter world, BlockPos pos, Direction side) {
        BlockState other = world.getBlockState(pos);
        return Block.of(other.getBlock()) instanceof BlockFence || other.isFaceSturdy(world, pos, side);
    }

    @Override
    public BlockState func_176221_a(BlockState state, BlockGetter world, BlockPos pos) {
        return state.setValue(field_176526_a, func_176524_e(world, pos.north(), Direction.SOUTH))
                .setValue(field_176525_b, func_176524_e(world, pos.east(), Direction.WEST))
                .setValue(field_176527_M, func_176524_e(world, pos.south(), Direction.NORTH))
                .setValue(field_176528_N, func_176524_e(world, pos.west(), Direction.EAST));
    }

    @Override
    public boolean func_149662_c(BlockState state) {
        return false;
    }

    @Override
    public boolean func_149686_d(BlockState state) {
        return false;
    }
}
