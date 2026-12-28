package dev.universalcraft.legacy;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;

public class BlockPane extends Block {
    public static final BooleanProperty field_176241_b = BlockStateProperties.NORTH;
    public static final BooleanProperty field_176242_M = BlockStateProperties.EAST;
    public static final BooleanProperty field_176243_N = BlockStateProperties.SOUTH;
    public static final BooleanProperty field_176244_O = BlockStateProperties.WEST;

    public BlockPane(Material material, boolean canDrop) {
        super(material);
        func_180632_j(field_176227_L.func_177621_b().setValue(field_176241_b, false).setValue(field_176242_M, false)
                .setValue(field_176243_N, false).setValue(field_176244_O, false));
    }

    @Override
    public BlockStateContainer func_180661_e() {
        return new BlockStateContainer(this, new Property<?>[] {field_176241_b, field_176242_M, field_176243_N, field_176244_O});
    }

    public boolean func_193393_b(BlockGetter world, BlockState other, BlockPos pos, Direction side) {
        return Block.of(other.getBlock()) instanceof BlockPane || other.isFaceSturdy(world, pos, side);
    }

    @Override
    public BlockState func_176221_a(BlockState state, BlockGetter world, BlockPos pos) {
        return state.setValue(field_176241_b, func_193393_b(world, world.getBlockState(pos.north()), pos.north(), Direction.SOUTH))
                .setValue(field_176242_M, func_193393_b(world, world.getBlockState(pos.east()), pos.east(), Direction.WEST))
                .setValue(field_176243_N, func_193393_b(world, world.getBlockState(pos.south()), pos.south(), Direction.NORTH))
                .setValue(field_176244_O, func_193393_b(world, world.getBlockState(pos.west()), pos.west(), Direction.EAST));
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
