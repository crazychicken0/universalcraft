package dev.universalcraft.legacy.game;

import dev.universalcraft.legacy.Block;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import java.util.Collection;

public final class LState {
    public static Block func_177230_c(BlockState s) {
        return Block.of(s.getBlock());
    }

    public static Comparable<?> func_177229_b(BlockState s, Property<?> p) {
        return s.getValue(p);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static BlockState func_177226_a(BlockState s, Property p, Comparable value) {
        return (BlockState) s.setValue(p, value);
    }

    public static Collection<Property<?>> func_177227_a(BlockState s) {
        return s.getProperties();
    }

    public static boolean func_185896_q(BlockState s) {
        return func_177230_c(s).func_149662_c(s);
    }

    public static boolean func_185915_l(BlockState s) {
        return func_177230_c(s).func_149721_r(s);
    }

    public static BlockState func_185899_b(BlockState s, BlockGetter world, BlockPos pos) {
        return func_177230_c(s).func_176221_a(s, world, pos);
    }

    public static AABB func_185890_d(BlockState s, BlockGetter world, BlockPos pos) {
        return func_177230_c(s).func_180646_a(s, world, pos);
    }

    public static AABB func_185900_c(BlockState s, BlockGetter world, BlockPos pos) {
        return func_177230_c(s).func_185496_a(s, world, pos);
    }

    public static boolean isSideSolid(BlockState s, BlockGetter world, BlockPos pos, Direction side) {
        return s.isFaceSturdy(world, pos, side);
    }
}
