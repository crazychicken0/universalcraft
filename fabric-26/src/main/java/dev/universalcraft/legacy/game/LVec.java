package dev.universalcraft.legacy.game;

import net.minecraft.world.phys.Vec3;

public final class LVec {
    public static Vec3 func_72432_b(Vec3 v) {
        return v.normalize();
    }

    public static Vec3 func_186678_a(Vec3 v, double by) {
        return v.scale(by);
    }

    public static double func_72436_e(Vec3 v, Vec3 other) {
        return v.distanceToSqr(other);
    }

    public static Vec3 func_178787_e(Vec3 v, Vec3 other) {
        return v.add(other);
    }
}
