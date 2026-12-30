package dev.universalcraft.neo;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Converts MC 26.4's 28-byte {@code DefaultVertexFormat.BLOCK} vertex buffer (Position, Color, UV0, UV2)
 * into MC 1.21.1's 32-byte layout (Position, Color, UV0, UV2, Normal+pad) for older mods that index
 * {@code MeshData.vertexBuffer()} directly with 1.21.1 offsets.
 */
public final class BlockVertexLayout {
    public static final int STRIDE_26 = 28;
    public static final int STRIDE_OLD = 32;

    private BlockVertexLayout() { }

    /**
     * Returns a direct native-order 32-byte-per-vertex copy when {@code src} holds {@code vertexCount}
     * 28-byte vertices; otherwise returns {@code src} unchanged. Does not modify {@code src}'s position or limit.
     */
    public static ByteBuffer convertBlock28To32(ByteBuffer src, int vertexCount) {
        if (src == null || vertexCount <= 0) return src;
        int start = src.position();
        int available = src.remaining();
        if (available != vertexCount * STRIDE_26) return src;

        ByteBuffer in = src.duplicate().order(ByteOrder.nativeOrder());
        in.position(start).limit(start + available);
        ByteBuffer out = ByteBuffer.allocateDirect(vertexCount * STRIDE_OLD).order(ByteOrder.nativeOrder());

        for (int v = 0; v < vertexCount; v++) {
            int inBase = start + v * STRIDE_26;
            int outBase = v * STRIDE_OLD;
            // Position (12), Color (4), UV0 (8), UV2 (4)
            out.putLong(outBase, in.getLong(inBase));
            out.putLong(outBase + 8, in.getLong(inBase + 8));
            out.putLong(outBase + 16, in.getLong(inBase + 16));
            out.putInt(outBase + 24, in.getInt(inBase + 24));
            out.putInt(outBase + 28, packDefaultNormal());
        }

        // Fill flat quad normals from (v1 - v0) x (v2 - v0) for complete quads.
        for (int q = 0; q + 3 < vertexCount; q += 4) {
            int b0 = start + q * STRIDE_26;
            int b1 = b0 + STRIDE_26;
            int b2 = b1 + STRIDE_26;
            float ax = in.getFloat(b1) - in.getFloat(b0);
            float ay = in.getFloat(b1 + 4) - in.getFloat(b0 + 4);
            float az = in.getFloat(b1 + 8) - in.getFloat(b0 + 8);
            float bx = in.getFloat(b2) - in.getFloat(b0);
            float by = in.getFloat(b2 + 4) - in.getFloat(b0 + 4);
            float bz = in.getFloat(b2 + 8) - in.getFloat(b0 + 8);
            float nx = ay * bz - az * by;
            float ny = az * bx - ax * bz;
            float nz = ax * by - ay * bx;
            int packed = packNormal(nx, ny, nz);
            for (int k = 0; k < 4; k++) {
                out.putInt((q + k) * STRIDE_OLD + 28, packed);
            }
        }

        out.position(0).limit(vertexCount * STRIDE_OLD);
        return out;
    }

    private static int packDefaultNormal() {
        return (127 & 0xFF) << 8; // (0, 1, 0, 0)
    }

    static int packNormal(float nx, float ny, float nz) {
        float lenSq = nx * nx + ny * ny + nz * nz;
        if (lenSq < 1.0e-12f) return packDefaultNormal();
        float inv = (float) (1.0 / Math.sqrt(lenSq));
        int bx = Math.max(-127, Math.min(127, Math.round(nx * inv * 127.0f)));
        int by = Math.max(-127, Math.min(127, Math.round(ny * inv * 127.0f)));
        int bz = Math.max(-127, Math.min(127, Math.round(nz * inv * 127.0f)));
        return (bx & 0xFF) | ((by & 0xFF) << 8) | ((bz & 0xFF) << 16);
    }
}
