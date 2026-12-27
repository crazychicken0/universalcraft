package dev.universalcraft.shim;

/**
 * The layout of vertex data in quads of mods made before 1.21.2: Minecraft's BLOCK vertex format of those versions, 32
 * bytes a vertex. Position as three floats, colour as four bytes R, G, B, A (an int read little-endian, so 0xAABBGGRR),
 * texture U and V as floats, block and sky light as two shorts, and the normal as three signed bytes and one of padding.
 * Forge's IQuadTransformer names the same offsets.
 */
public final class ModelsVertices {
    private ModelsVertices() {}

    public static final int STRIDE = 8, POSITION = 0, COLOR = 3, UV0 = 4, UV2 = 6, NORMAL = 7;

    public static float x(int[] v, int vertex) {
        return Float.intBitsToFloat(v[vertex * STRIDE + POSITION]);
    }

    public static float y(int[] v, int vertex) {
        return Float.intBitsToFloat(v[vertex * STRIDE + POSITION + 1]);
    }

    public static float z(int[] v, int vertex) {
        return Float.intBitsToFloat(v[vertex * STRIDE + POSITION + 2]);
    }

    public static float u(int[] v, int vertex) {
        return Float.intBitsToFloat(v[vertex * STRIDE + UV0]);
    }

    public static float v(int[] v, int vertex) {
        return Float.intBitsToFloat(v[vertex * STRIDE + UV0 + 1]);
    }

    /** The colour as 0xAARRGGBB, as Fabric's renderer and 26.4 take it. */
    public static int argb(int[] v, int vertex) {
        int abgr = v[vertex * STRIDE + COLOR];
        return (abgr & 0xFF00FF00) | (abgr & 0xFF) << 16 | (abgr >>> 16) & 0xFF;
    }

    /** The old colour int from 0xAARRGGBB. */
    public static int abgr(int argb) {
        return (argb & 0xFF00FF00) | (argb & 0xFF) << 16 | (argb >>> 16) & 0xFF;
    }

    /** Packed light as the game packs it: block light in the low 16 bits, sky light in the high ones. */
    public static int light(int[] v, int vertex) {
        return v[vertex * STRIDE + UV2];
    }

    /** The normal's components, from -1 to 1; all three are 0 when the quad has no normal of its own. */
    public static float normal(int[] v, int vertex, int axis) {
        return (byte) (v[vertex * STRIDE + NORMAL] >> (8 * axis)) / 127.0F;
    }

    public static boolean hasNormal(int[] v, int vertex) {
        return (v[vertex * STRIDE + NORMAL] & 0xFFFFFF) != 0;
    }

    public static int packNormal(float x, float y, float z) {
        return ((byte) Math.round(x * 127.0F) & 0xFF) | ((byte) Math.round(y * 127.0F) & 0xFF) << 8 | ((byte) Math.round(z * 127.0F) & 0xFF) << 16;
    }
}
