package dev.universalcraft.shim;

import java.util.Arrays;

/**
 * The vertices one old immediate-mode draw wrote (Tesselator / BufferBuilder before 1.21), as the old buffer held
 * them: a position, and a texture coordinate and colour only if the vertex format had them. Plain Java, so it is the
 * same on every target; GuiImmediate turns a finished mesh into GUI quads.
 *
 * <p>The GUI only draws quads, so the triangle modes are turned into quads that repeat a corner (a quad a, b, c, c
 * covers exactly the triangle a, b, c). Lines and points have no faithful GUI form and are refused when the draw
 * begins.
 */
public final class GuiImmediateMesh {
    public static final int QUADS = 0, TRIANGLES = 1, TRIANGLE_STRIP = 2, TRIANGLE_FAN = 3;
    /** The colour a vertex has when its format has none, or none was set: opaque white. */
    public static final int WHITE = 0xFFFFFFFF;

    private float[] xyz = new float[3 * 16];
    private float[] uv = new float[2 * 16];
    private int[] colors = new int[16];
    private int count;
    private int mode = -1;
    private boolean hasUv, hasColor;

    /** The mode for a vertex mode's name (VertexFormat.Mode or PrimitiveTopology). */
    public static int mode(String name) {
        return switch (name) {
            case "QUADS" -> QUADS;
            case "TRIANGLES" -> TRIANGLES;
            case "TRIANGLE_STRIP" -> TRIANGLE_STRIP;
            case "TRIANGLE_FAN" -> TRIANGLE_FAN;
            default -> throw new UnsupportedOperationException("UniversalCraft: an old mod draws " + name
                    + " with Tesselator in a GUI; only quads and triangles have a GUI form");
        };
    }

    public void begin(int mode, boolean hasUv, boolean hasColor) {
        if (this.mode >= 0) throw new IllegalStateException("Already building!");
        this.mode = mode;
        this.hasUv = hasUv;
        this.hasColor = hasColor;
        count = 0;
    }

    public boolean building() { return mode >= 0; }

    public void addVertex(float x, float y, float z) {
        if (mode < 0) throw new IllegalStateException("Not building!");
        if (count == colors.length) {
            xyz = Arrays.copyOf(xyz, xyz.length * 2);
            uv = Arrays.copyOf(uv, uv.length * 2);
            colors = Arrays.copyOf(colors, colors.length * 2);
        }
        xyz[3 * count] = x;
        xyz[3 * count + 1] = y;
        xyz[3 * count + 2] = z;
        uv[2 * count] = 0;
        uv[2 * count + 1] = 0;
        colors[count] = WHITE;
        count++;
    }

    /** Sets the texture coordinate of the vertex begun last; ignored when the format has none, as the old buffer did. */
    public void uv(float u, float v) {
        if (!hasUv || count == 0) return;
        uv[2 * count - 2] = u;
        uv[2 * count - 1] = v;
    }

    public void argb(int argb) {
        if (!hasColor || count == 0) return;
        colors[count - 1] = argb;
    }

    public void rgba(int r, int g, int b, int a) {
        argb((a & 255) << 24 | (r & 255) << 16 | (g & 255) << 8 | (b & 255));
    }

    /** Ends building and hands over what was built; the mesh can begin again. */
    public GuiImmediateMesh end() {
        if (mode < 0) throw new IllegalStateException("Not building!");
        GuiImmediateMesh done = new GuiImmediateMesh();
        done.xyz = Arrays.copyOf(xyz, 3 * count);
        done.uv = Arrays.copyOf(uv, 2 * count);
        done.colors = Arrays.copyOf(colors, count);
        done.count = count;
        done.mode = mode;
        done.hasUv = hasUv;
        done.hasColor = hasColor;
        discard();
        return done;
    }

    /** Drops what was built (BufferBuilder.discard / clear). */
    public void discard() {
        mode = -1;
        count = 0;
    }

    public int vertexCount() { return count; }
    public boolean hasUv() { return hasUv; }
    public boolean hasColor() { return hasColor; }
    public float x(int i) { return xyz[3 * i]; }
    public float y(int i) { return xyz[3 * i + 1]; }
    public float u(int i) { return uv[2 * i]; }
    public float v(int i) { return uv[2 * i + 1]; }
    public int colorAt(int i) { return colors[i]; }

    /** The vertices of the quads to draw, four per quad, as indices into this mesh. */
    public int[] quads() {
        int n = count;
        switch (built()) {
            case QUADS -> {
                int[] out = new int[n / 4 * 4];
                for (int i = 0; i < out.length; i++) out[i] = i;
                return out;
            }
            case TRIANGLES -> {
                int t = n / 3;
                int[] out = new int[4 * t];
                for (int i = 0; i < t; i++) triangle(out, i, 3 * i, 3 * i + 1, 3 * i + 2);
                return out;
            }
            case TRIANGLE_STRIP -> {
                int t = Math.max(0, n - 2);
                int[] out = new int[4 * t];
                for (int i = 0; i < t; i++) triangle(out, i, i, i + 1, i + 2);
                return out;
            }
            case TRIANGLE_FAN -> {
                int t = Math.max(0, n - 2);
                int[] out = new int[4 * t];
                for (int i = 0; i < t; i++) triangle(out, i, 0, i + 1, i + 2);
                return out;
            }
            default -> throw new IllegalStateException("mode " + built());
        }
    }

    private int built() { return mode; }

    private static void triangle(int[] out, int i, int a, int b, int c) {
        out[4 * i] = a;
        out[4 * i + 1] = b;
        out[4 * i + 2] = c;
        out[4 * i + 3] = c;
    }
}
