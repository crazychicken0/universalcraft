package dev.universalcraft.neo;

import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class BlockVertexLayoutTest {
    @Test
    void converts28ByteQuadTo32ByteWithComputedNormal() {
        int vertices = 4;
        ByteBuffer src = ByteBuffer.allocateDirect(vertices * 28).order(ByteOrder.nativeOrder());
        // Counter-clockwise quad in XZ plane -> normal points +Y.
        float[][] pos = {
                {0f, 0f, 0f},
                {0f, 0f, 1f},
                {1f, 0f, 1f},
                {1f, 0f, 0f}
        };
        for (int v = 0; v < vertices; v++) {
            int base = v * 28;
            src.putFloat(base, pos[v][0]);
            src.putFloat(base + 4, pos[v][1]);
            src.putFloat(base + 8, pos[v][2]);
            src.putInt(base + 12, 0xFF112233 + v);
            src.putFloat(base + 16, v * 0.25f);
            src.putFloat(base + 20, v * 0.125f);
            src.putInt(base + 24, 0x00F000F0);
        }
        src.position(0).limit(vertices * 28);

        ByteBuffer out = BlockVertexLayout.convertBlock28To32(src, vertices);
        assertEquals(vertices * 32, out.remaining());
        assertEquals(0, src.position());
        assertEquals(vertices * 28, src.limit());

        for (int v = 0; v < vertices; v++) {
            int base = v * 32;
            assertEquals(pos[v][0], out.getFloat(base));
            assertEquals(pos[v][1], out.getFloat(base + 4));
            assertEquals(pos[v][2], out.getFloat(base + 8));
            assertEquals(0xFF112233 + v, out.getInt(base + 12));
            assertEquals(v * 0.25f, out.getFloat(base + 16));
            assertEquals(v * 0.125f, out.getFloat(base + 20));
            assertEquals(0x00F000F0, out.getInt(base + 24));
            assertEquals((byte) 0, out.get(base + 28));
            assertEquals((byte) 127, out.get(base + 29));
            assertEquals((byte) 0, out.get(base + 30));
            assertEquals((byte) 0, out.get(base + 31));
        }
    }

    @Test
    void leavesNon28ByteBuffersUntouched() {
        ByteBuffer other = ByteBuffer.allocateDirect(4 * 32).order(ByteOrder.nativeOrder());
        assertSame(other, BlockVertexLayout.convertBlock28To32(other, 4));
        assertSame(other, BlockVertexLayout.convertBlock28To32(other, 0));
    }
}
