package dev.universalcraft.shim;

/** NeoForge lets a mod allow shaped recipes larger than the crafting table's 3 by 3, for its own crafting machines. */
public final class NeoCraftingSize {
    private static volatile int width = 3;
    private static volatile int height = 3;

    private NeoCraftingSize() {
    }

    /** As NeoForge's ShapedRecipePattern.setCraftingSize: the limits only grow. */
    public static synchronized void setCraftingSize(int maxWidth, int maxHeight) {
        width = Math.max(width, maxWidth);
        height = Math.max(height, maxHeight);
    }

    public static int width() {
        return width;
    }

    public static int height() {
        return height;
    }
}
