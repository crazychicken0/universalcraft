package dev.universalcraft.legacy.game;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

public final class LPos {
    public static int func_177958_n(BlockPos p) {
        return p.getX();
    }

    public static int func_177956_o(BlockPos p) {
        return p.getY();
    }

    public static int func_177952_p(BlockPos p) {
        return p.getZ();
    }

    public static BlockPos func_177984_a(BlockPos p) {
        return p.above();
    }

    public static BlockPos func_177977_b(BlockPos p) {
        return p.below();
    }

    public static BlockPos func_177978_c(BlockPos p) {
        return p.north();
    }

    public static BlockPos func_177968_d(BlockPos p) {
        return p.south();
    }

    public static BlockPos func_177976_e(BlockPos p) {
        return p.west();
    }

    public static BlockPos func_177974_f(BlockPos p) {
        return p.east();
    }

    public static BlockPos func_177981_b(BlockPos p, int n) {
        return p.above(n);
    }

    public static BlockPos func_177979_c(BlockPos p, int n) {
        return p.below(n);
    }

    public static BlockPos func_177972_a(BlockPos p, Direction d) {
        return p.relative(d);
    }

    public static BlockPos func_177967_a(BlockPos p, Direction d, int n) {
        return p.relative(d, n);
    }

    public static BlockPos func_177982_a(BlockPos p, int x, int y, int z) {
        return p.offset(x, y, z);
    }

    public static long func_177986_g(BlockPos p) {
        return p.asLong();
    }

    public static BlockPos func_177969_a(long packed) {
        return BlockPos.of(packed);
    }

    public static double func_177957_d(BlockPos p, double x, double y, double z) {
        return (p.getX() - x) * (p.getX() - x) + (p.getY() - y) * (p.getY() - y) + (p.getZ() - z) * (p.getZ() - z);
    }

    public static double func_185332_f(BlockPos p, int x, int y, int z) {
        return Math.sqrt(func_177957_d(p, x, y, z));
    }
}
