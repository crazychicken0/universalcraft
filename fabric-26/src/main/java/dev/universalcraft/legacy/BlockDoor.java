package dev.universalcraft.legacy;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;

public class BlockDoor extends Block {
    public static final EnumProperty<Direction> field_176520_a = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty field_176519_b = BlockStateProperties.OPEN;
    public static final EnumProperty<DoorHingeSide> field_176521_M = BlockStateProperties.DOOR_HINGE;
    public static final BooleanProperty field_176522_N = BlockStateProperties.POWERED;
    public static final EnumProperty<DoubleBlockHalf> field_176523_O = BlockStateProperties.DOUBLE_BLOCK_HALF;

    public BlockDoor(Material material) {
        super(material);
    }

    @Override
    public BlockStateContainer func_180661_e() {
        return new BlockStateContainer(this, new Property<?>[] {field_176520_a, field_176519_b, field_176521_M, field_176522_N, field_176523_O});
    }

    @Override
    public boolean func_149662_c(BlockState state) {
        return false;
    }
}
