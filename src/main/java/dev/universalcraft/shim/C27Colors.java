package dev.universalcraft.shim;

/** Mth.color(float, float, float), gone from the game: three parts from 0 to 1 packed as 0xRRGGBB. */
public final class C27Colors {
    private C27Colors() {
    }

    public static int color(float red, float green, float blue) {
        return (int) (red * 255.0F) << 16 | (int) (green * 255.0F) << 8 | (int) (blue * 255.0F);
    }
}