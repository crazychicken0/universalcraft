package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.ARGB;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The buffers that a renderer written before 1.21.9 draws into. Since 1.21.9 renderers submit what they draw to a
 * {@link SubmitNodeCollector}, which draws it later in the frame. Old renderers instead wrote vertices into the buffer
 * of each render type at once, with every position already transformed by the pose stack they were given (the stack
 * the game hands to submit, set up the same way). So this records each vertex as it is written and, in {@link #submit},
 * hands every render type's vertices to the collector as custom geometry, which writes them unchanged into the same
 * buffer the old game would have used. The pose the collector passes back is ignored, because the positions are final.
 */
public final class RenderCapture implements MultiBufferSource {
    private final Map<RenderType, Recorded> buffers = new LinkedHashMap<>();
    private final SubmitNodeCollector collector;

    public RenderCapture(SubmitNodeCollector collector) {
        this.collector = collector;
    }

    /** The collector of the frame being drawn. */
    public SubmitNodeCollector collector() {
        return collector;
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        return buffers.computeIfAbsent(type, t -> new Recorded());
    }

    /** Hands everything recorded to the collector. */
    public void submit() {
        buffers.forEach((type, recorded) -> {
            if (recorded.count > 0) collector.submitCustomGeometry(new PoseStack(), type, (pose, out) -> recorded.replay(out));
        });
        buffers.clear();
    }

    /** Vertices as they were written: which elements were set, and their values. */
    static final class Recorded implements VertexConsumer {
        private static final int COLOR = 1, UV0 = 2, UV1 = 4, UV2 = 8, NORMAL = 16;
        private static final int FLOATS = 8, INTS = 4;
        private float[] f = new float[FLOATS * 64];
        private int[] i = new int[INTS * 64];
        int count;

        private int at() {
            if (count == 0) throw new IllegalStateException("Not building!");
            return count - 1;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            if ((count + 1) * FLOATS > f.length) {
                f = Arrays.copyOf(f, f.length * 2);
                i = Arrays.copyOf(i, i.length * 2);
            }
            int v = count++;
            f[v * FLOATS] = x;
            f[v * FLOATS + 1] = y;
            f[v * FLOATS + 2] = z;
            i[v * INTS] = 0;
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            int v = at();
            i[v * INTS] |= COLOR;
            i[v * INTS + 1] = ARGB.color(a, r, g, b);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float w) {
            int v = at();
            i[v * INTS] |= UV0;
            f[v * FLOATS + 3] = u;
            f[v * FLOATS + 4] = w;
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int w) {
            int v = at();
            i[v * INTS] |= UV1;
            i[v * INTS + 2] = u & 0xFFFF | w << 16;
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int w) {
            int v = at();
            i[v * INTS] |= UV2;
            i[v * INTS + 3] = u & 0xFFFF | w << 16;
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            int v = at();
            i[v * INTS] |= NORMAL;
            f[v * FLOATS + 5] = x;
            f[v * FLOATS + 6] = y;
            f[v * FLOATS + 7] = z;
            return this;
        }

        void replay(VertexConsumer out) {
            for (int v = 0; v < count; v++) {
                int b = v * FLOATS, k = v * INTS, set = i[k];
                out.addVertex(f[b], f[b + 1], f[b + 2]);
                if ((set & COLOR) != 0) out.setColor(i[k + 1]);
                if ((set & UV0) != 0) out.setUv(f[b + 3], f[b + 4]);
                if ((set & UV1) != 0) out.setUv1(i[k + 2] & 0xFFFF, i[k + 2] >>> 16);
                if ((set & UV2) != 0) out.setUv2(i[k + 3] & 0xFFFF, i[k + 3] >>> 16);
                if ((set & NORMAL) != 0) out.setNormal(f[b + 5], f[b + 6], f[b + 7]);
            }
        }
    }
}
