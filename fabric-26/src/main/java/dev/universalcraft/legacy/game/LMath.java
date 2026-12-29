package dev.universalcraft.legacy.game;

import net.minecraft.util.Mth;

public final class LMath {
    public static int func_76125_a(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    public static float func_76131_a(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    public static double func_151237_a(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    public static int func_76141_d(float value) {
        return Mth.floor(value);
    }

    public static int func_76128_c(double value) {
        return Mth.floor(value);
    }

    public static int func_76123_f(float value) {
        return Mth.ceil(value);
    }

    public static int func_76143_f(double value) {
        return Mth.ceil(value);
    }

    public static float func_76126_a(float value) {
        return Mth.sin(value);
    }

    public static float func_76134_b(float value) {
        return Mth.cos(value);
    }

    public static float func_76135_e(float value) {
        return Math.abs(value);
    }

    public static float func_76129_c(float value) {
        return (float) Math.sqrt(value);
    }
}
