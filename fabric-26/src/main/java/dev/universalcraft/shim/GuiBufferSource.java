package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.MapRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.joml.Matrix3x2f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The buffer source of before 26.1 for GUI drawing: GuiGraphics.bufferSource() and MultiBufferSource.immediate(the
 * Tesselator's builder) inside a screen or the HUD. Mods wrote vertices into it per render type, already placed by the
 * GUI pose stack (in the GUI's 3D space: x and y in GUI pixels, z towards the viewer), and it drew them with each
 * type's own pipeline under the GUI projection, with depth.
 *
 * <p>26.4 builds the GUI from 2D elements, but draws 3D content in a GUI through pictures in pictures: geometry drawn
 * into a texture of its own, with depth, then blitted into the GUI. So this records what is written (as
 * {@link RenderCapture} does for the world), and ending a batch adds a {@link GuiBufferPicture} covering it, which
 * {@link GuiBufferPictures} draws through the same render types. The batch is also ended, as GuiGraphics did after its
 * own draws, before the next thing the game adds to the frame's GUI, and when the frame's GUI is drawn.
 */
public final class GuiBufferSource extends RenderBufferSource {
    /** Sources with something written and not yet drawn. */
    private static final List<GuiBufferSource> OPEN = new ArrayList<>();
    private static final Map<GuiGraphicsExtractor, GuiBufferSource> OWN = new WeakHashMap<>();
    private static boolean flushing;
    private static GuiGraphicsExtractor frame;
    private static boolean registered;

    /** GuiBufferPictures is registered with the game's GUI renderer (needs Fabric API's rendering module). */
    public static void registered() { registered = true; }

    /** The extractor of the frame whose GUI is being extracted (GuiBufferFrameMixin), null between frames. */
    public static void frame(GuiGraphicsExtractor g) { frame = g; }

    static GuiGraphicsExtractor frame() { return frame; }

    private final GuiGraphicsExtractor g;
    private final GuiRenderState state;
    private final List<Op> ops = new ArrayList<>();
    private RenderType last;

    sealed interface Op permits Geometry, MapDraw {
        Matrix3x2f correction();
        ScreenRectangle scissor();
    }

    /** Vertices written for one render type, at GUI positions the extractor's pose (correction) still has to place. */
    record Geometry(RenderType type, Matrix3x2f correction, ScreenRectangle scissor, RenderCapture.Recorded vertices) implements Op {}

    /** MapRenderer.render(pose, this, ...) of before 26.1: the map drawn with the pose it was given. */
    record MapDraw(MapRenderState map, Matrix4f pose, boolean active, int light, Matrix3x2f correction, ScreenRectangle scissor) implements Op {}

    private GuiBufferSource(GuiGraphicsExtractor g) {
        if (!registered) throw new IllegalStateException("UniversalCraft: an old mod drew into a GUI buffer source, which needs Fabric API's rendering module (fabric-rendering-v1)");
        this.g = g;
        this.state = GuiImmediate.state(g);
    }

    /** GuiGraphics.bufferSource(): the one buffer source of this extractor. */
    static GuiBufferSource of(GuiGraphicsExtractor g) {
        return OWN.computeIfAbsent(g, GuiBufferSource::new);
    }

    /** MultiBufferSource.immediate(builder): a buffer source of its own, drawn when the mod ends its batch. */
    static GuiBufferSource immediate(GuiGraphicsExtractor g) {
        return new GuiBufferSource(g);
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        Matrix3x2f correction = GuiImmediate.correction(g);
        ScreenRectangle scissor = GuiImmediate.scissor(g);
        last = type;
        if (!ops.isEmpty() && ops.getLast() instanceof Geometry geo && geo.type == type
                && geo.correction.equals(correction) && Objects.equals(geo.scissor, scissor)) return geo.vertices;
        RenderCapture.Recorded vertices = new RenderCapture.Recorded();
        add(new Geometry(type, correction, scissor, vertices));
        return vertices;
    }

    void map(MapRenderState map, PoseStack pose, boolean active, int light) {
        add(new MapDraw(map, new Matrix4f(pose.last().pose()), active, light, GuiImmediate.correction(g), GuiImmediate.scissor(g)));
    }

    private void add(Op op) {
        ops.add(op);
        if (!OPEN.contains(this)) OPEN.add(this);
    }

    @Override
    public void endBatch() { flush(op -> true); }

    @Override
    public void endBatch(RenderType type) { flush(op -> op instanceof Geometry geo && geo.type == type); }

    @Override
    public void endLastBatch() {
        RenderType type = last;
        if (type != null) endBatch(type);
    }

    /** Before the game adds anything else to {@code state}: what old mods wrote first is drawn first. */
    public static void flushBefore(GuiRenderState state) {
        if (flushing || OPEN.isEmpty()) return;
        for (GuiBufferSource s : List.copyOf(OPEN)) if (s.state == state) s.endBatch();
    }

    /** The frame's GUI is drawn now: end every batch left open. */
    public static void flushAll() {
        if (flushing) return;
        for (GuiBufferSource s : List.copyOf(OPEN)) s.endBatch();
        OPEN.clear();
        OWN.clear();
        frame = null;
    }

    private void flush(Predicate<Op> which) {
        List<Op> taken = new ArrayList<>();
        ops.removeIf(op -> which.test(op) && taken.add(op));
        if (ops.isEmpty()) OPEN.remove(this);
        if (taken.isEmpty()) return;
        // One picture per run of draws with the same scissor area.
        int from = 0;
        for (int i = 1; i <= taken.size(); i++) {
            if (i < taken.size() && Objects.equals(taken.get(i).scissor(), taken.get(from).scissor())) continue;
            picture(taken.subList(from, i));
            from = i;
        }
    }

    private void picture(List<Op> run) {
        Bounds b = new Bounds();
        for (Op op : run) {
            if (op instanceof Geometry geo) geo.vertices.replay(b.through(geo.correction));
            else if (op instanceof MapDraw m) {
                Vector3f p = new Vector3f();
                for (int corner = 0; corner < 4; corner++) {
                    m.pose.transformPosition(corner % 2 * 128f, corner / 2 * 128f, 0, p);
                    b.add(m.correction, p.x, p.y);
                }
            }
        }
        if (b.empty()) return;
        ScreenRectangle scissor = run.getFirst().scissor();
        int x0 = Math.max(0, (int) Math.floor(b.x0)), y0 = Math.max(0, (int) Math.floor(b.y0));
        int x1 = Math.min(g.guiWidth(), (int) Math.ceil(b.x1)), y1 = Math.min(g.guiHeight(), (int) Math.ceil(b.y1));
        if (scissor != null) {
            x0 = Math.max(x0, scissor.left()); y0 = Math.max(y0, scissor.top());
            x1 = Math.min(x1, scissor.right()); y1 = Math.min(y1, scissor.bottom());
        }
        if (x1 <= x0 || y1 <= y0) return;
        GuiBufferPicture picture = new GuiBufferPicture(List.copyOf(run), GuiBufferPictures.nextSlot(), x0, y0, x1, y1, scissor);
        flushing = true;
        try {
            state.addPicturesInPictureState(picture);
        } finally {
            flushing = false;
        }
    }

    /** The GUI area that recorded positions cover once the extractor's pose places them. */
    static final class Bounds {
        float x0 = Float.POSITIVE_INFINITY, y0 = Float.POSITIVE_INFINITY, x1 = Float.NEGATIVE_INFINITY, y1 = Float.NEGATIVE_INFINITY;

        boolean empty() { return x0 > x1; }

        void add(Matrix3x2f c, float x, float y) {
            float px = c.m00 * x + c.m10 * y + c.m20, py = c.m01 * x + c.m11 * y + c.m21;
            x0 = Math.min(x0, px); y0 = Math.min(y0, py); x1 = Math.max(x1, px); y1 = Math.max(y1, py);
        }

        VertexConsumer through(Matrix3x2f c) {
            return new Placed(null, null) {
                @Override
                public VertexConsumer addVertex(float x, float y, float z) {
                    add(c, x, y);
                    return this;
                }
            };
        }
    }

    /** Writes recorded vertices on, with their positions moved by a matrix; every other element passes unchanged. */
    static class Placed implements VertexConsumer {
        private final VertexConsumer out;
        private final Matrix4f m;
        private final Vector3f p = new Vector3f();

        Placed(VertexConsumer out, Matrix4f m) {
            this.out = out;
            this.m = m;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            m.transformPosition(x, y, z, p);
            out.addVertex(p.x, p.y, p.z);
            return this;
        }

        @Override public VertexConsumer setColor(int r, int g, int b, int a) { if (out != null) out.setColor(r, g, b, a); return this; }
        @Override public VertexConsumer setColor(int argb) { if (out != null) out.setColor(argb); return this; }
        @Override public VertexConsumer setUv(float u, float v) { if (out != null) out.setUv(u, v); return this; }
        @Override public VertexConsumer setUv1(int u, int v) { if (out != null) out.setUv1(u, v); return this; }
        @Override public VertexConsumer setUv2(int u, int v) { if (out != null) out.setUv2(u, v); return this; }
        @Override public VertexConsumer setUv3(float u, float v) { if (out != null) out.setUv3(u, v); return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { if (out != null) out.setNormal(x, y, z); return this; }
        @Override public VertexConsumer setLineWidth(float width) { if (out != null) out.setLineWidth(width); return this; }
    }
}
