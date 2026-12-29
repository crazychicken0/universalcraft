package dev.universalcraft.legacy.client;

/** The GL state old screens set around their draws: colour and the 2D transform are kept, the rest has no meaning now. */
public final class GlStateManager {
    public enum SourceFactor { ALPHA, ONE, SRC_ALPHA, SRC_COLOR, ZERO, DST_COLOR, DST_ALPHA, ONE_MINUS_SRC_ALPHA, ONE_MINUS_DST_COLOR, ONE_MINUS_DST_ALPHA, ONE_MINUS_SRC_COLOR, ONE_MINUS_CONSTANT_ALPHA, ONE_MINUS_CONSTANT_COLOR, CONSTANT_ALPHA, CONSTANT_COLOR, SRC_ALPHA_SATURATE }

    public enum DestFactor { ONE, SRC_ALPHA, SRC_COLOR, ZERO, DST_COLOR, DST_ALPHA, ONE_MINUS_SRC_ALPHA, ONE_MINUS_DST_COLOR, ONE_MINUS_DST_ALPHA, ONE_MINUS_SRC_COLOR, ONE_MINUS_CONSTANT_ALPHA, ONE_MINUS_CONSTANT_COLOR, CONSTANT_ALPHA, CONSTANT_COLOR }

    public static void func_179131_c(float red, float green, float blue, float alpha) {
        Draw.color = (int) (alpha * 255) << 24 | (int) (red * 255) << 16 | (int) (green * 255) << 8 | (int) (blue * 255);
    }

    public static void func_179124_c(float red, float green, float blue) {
        func_179131_c(red, green, blue, 1);
    }

    public static void func_179117_G() {
        Draw.color = -1;
    }

    public static void func_179094_E() {
        Draw.push();
    }

    public static void func_179121_F() {
        Draw.pop();
    }

    public static void func_179109_b(float x, float y, float z) {
        if (Draw.graphics != null) Draw.graphics.pose().translate(x, y);
    }

    public static void func_179137_b(double x, double y, double z) {
        func_179109_b((float) x, (float) y, (float) z);
    }

    public static void func_179152_a(float x, float y, float z) {
        if (Draw.graphics != null) Draw.graphics.pose().scale(x, y);
    }

    public static void func_179139_a(double x, double y, double z) {
        func_179152_a((float) x, (float) y, (float) z);
    }

    /** Only a turn in the screen's plane can be shown. */
    public static void func_179114_b(float angle, float x, float y, float z) {
        if (Draw.graphics != null && z != 0) Draw.graphics.pose().rotate((float) Math.toRadians(z > 0 ? angle : -angle));
    }

    public static void func_179147_l() { }
    public static void func_179084_k() { }
    public static void func_179098_w() { }
    public static void func_179090_x() { }
    public static void func_179145_e() { }
    public static void func_179140_f() { }
    public static void func_179126_j() { }
    public static void func_179097_i() { }
    public static void func_179091_B() { }
    public static void func_179101_C() { }
    public static void func_179141_d() { }
    public static void func_179118_c() { }
    public static void func_179089_o() { }
    public static void func_179129_p() { }
    public static void func_179132_a(boolean write) { }
    public static void func_187401_a(SourceFactor source, DestFactor dest) { }
    public static void func_187428_a(SourceFactor source, DestFactor dest, SourceFactor sourceAlpha, DestFactor destAlpha) { }
    public static void func_179120_a(int source, int dest, int sourceAlpha, int destAlpha) { }
    public static void func_179112_b(int source, int dest) { }
    public static void func_187432_a(float x, float y, float z) { }
}
