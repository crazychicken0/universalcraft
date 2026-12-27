package dev.universalcraft.shim;

import net.minecraft.util.ARGB;

/** Stands in for FastColor, whose classes became ARGB in 1.21.2. The members have the names mods refer to them by. */
public class OldColors {
    /** as8BitChannel */
    public static int method_59553(float value) { return ARGB.as8BitChannel(value); }

    /** FastColor.ARGB32 */
    public static class Argb {
        public static int method_27762(int c) { return c >>> 24; }
        public static int method_27765(int c) { return c >> 16 & 255; }
        public static int method_27766(int c) { return c >> 8 & 255; }
        public static int method_27767(int c) { return c & 255; }
        public static int method_27764(int a, int r, int g, int b) { return a << 24 | r << 16 | g << 8 | b; }
        public static int method_57173(int r, int g, int b) { return method_27764(255, r, g, b); }
        public static int method_58144(int a, int rgb) { return a << 24 | rgb & 0xFFFFFF; }
        public static int method_57174(int c) { return c | 0xFF000000; }
        public static int method_27763(int a, int b) {
            return method_27764(method_27762(a) * method_27762(b) / 255, method_27765(a) * method_27765(b) / 255,
                method_27766(a) * method_27766(b) / 255, method_27767(a) * method_27767(b) / 255);
        }
        public static int method_48780(float t, int a, int b) {
            return method_27764(net.minecraft.util.Mth.lerpInt(t, method_27762(a), method_27762(b)), net.minecraft.util.Mth.lerpInt(t, method_27765(a), method_27765(b)),
                net.minecraft.util.Mth.lerpInt(t, method_27766(a), method_27766(b)), net.minecraft.util.Mth.lerpInt(t, method_27767(a), method_27767(b)));
        }
        public static int method_59554(float a, float r, float g, float b) { return ARGB.colorFromFloat(a, r, g, b); }
        public static int method_60676(int a, int b) { return ARGB.average(a, b); }
    }

    /** FastColor.ABGR32 */
    public static class Abgr {
        public static int method_48342(int c) { return c >>> 24; }
        public static int method_48345(int c) { return c & 255; }
        public static int method_48346(int c) { return c >> 8 & 255; }
        public static int method_48347(int c) { return c >> 16 & 255; }
        public static int method_48348(int c) { return c & 0xFFFFFF; }
        public static int method_48548(int c) { return c | 0xFF000000; }
        public static int method_48344(int a, int b, int g, int r) { return a << 24 | b << 16 | g << 8 | r; }
        public static int method_48343(int a, int bgr) { return a << 24 | bgr & 0xFFFFFF; }
        public static int method_60675(int argb) { return argb & 0xFF00FF00 | (argb & 0xFF0000) >> 16 | (argb & 0xFF) << 16; }
    }
}