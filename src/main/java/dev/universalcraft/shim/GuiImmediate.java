package dev.universalcraft.shim;

import com.mojang.blaze3d.opengl.GlProgram;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import java.lang.reflect.Field;
import java.util.Deque;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;

/**
 * Immediate-mode drawing as GUI code before 1.21 did it (rules in gui3.rules):
 * <pre>
 *   RenderSystem.setShader(GameRenderer::getPositionTexShader); RenderSystem.setShaderTexture(0, texture);
 *   BufferBuilder b = Tesselator.getInstance().getBuilder(); b.begin(QUADS, POSITION_TEX);
 *   b.vertex(matrix, x, y, z).uv(u, v).endVertex(); ...
 *   BufferUploader.drawWithShader(b.end());
 * </pre>
 * Since 1.21.6 a GUI is not drawn while screens run: they record what to draw into the frame's GUI render state, which
 * the game draws afterwards in order. So the builder here only collects the vertices (GuiImmediateBuilder), and
 * drawWithShader records them as one GUI element: quads, with the texture set last, coloured by the vertex colours
 * (if the shader had them) times the shader colour, blended as GuiBlend says, clipped by the screen's scissor.
 *
 * <p>The shaders are those of the GUI pipelines: position and position-colour (untextured), position-tex,
 * position-tex-colour and position-colour-tex (textured). The getters for them answer no program: they only tell
 * setShader which one the supplier named. Any other shader (lightmap, entity, a mod's own) is refused when drawn.
 *
 * <p>Vertex positions: old mods transformed them by the matrix of the PoseStack they drew with, which for GUI code is
 * {@code graphics.pose()} (GuiPose); the game's own transforms of the GUI pose since then (a container screen's
 * offset, say) are applied on top, as they were part of that matrix before. Depth is dropped: order decides.
 *
 * <p>Drawing is only translated inside a GUI frame (between the frame's GuiGraphics being made and the GUI being
 * drawn). Outside one (world rendering, screen overlays) it fails with a message, as there is nothing to draw into.
 */
public final class GuiImmediate {
    private GuiImmediate() {}

    // ---- the GUI frame being recorded (GuiFrameMixin) ----
    private static GuiGraphics frame;

    /** A GUI frame starts recording into {@code g}. */
    public static void frame(GuiGraphics g) {
        frame = g;
        GuiBlend.reset();
    }

    /** The frame's GUI is being drawn: nothing more can be recorded into it. */
    public static void endFrame() { frame = null; }

    // ---- shaders ----
    static final int NONE = 0, POSITION = 1, POSITION_COLOR = 2, POSITION_TEX = 3, POSITION_TEX_COLOR = 4, POSITION_COLOR_TEX = 5;
    private static int asked, shader;

    public static GlProgram positionShader() { asked = POSITION; return null; }
    public static GlProgram positionColorShader() { asked = POSITION_COLOR; return null; }
    public static GlProgram positionTexShader() { asked = POSITION_TEX; return null; }
    public static GlProgram positionTexColorShader() { asked = POSITION_TEX_COLOR; return null; }
    public static GlProgram positionColorTexShader() { asked = POSITION_COLOR_TEX; return null; }

    /** RenderSystem.setShader(supplier): remembers which of the GUI shaders the supplier names. */
    public static void setShader(Supplier<?> supplier) {
        asked = NONE;
        Object program = supplier.get();
        shader = program == null ? asked : NONE;
        asked = NONE;
    }

    static boolean textured(int shader) { return shader >= POSITION_TEX; }
    static boolean coloured(int shader) { return shader == POSITION_COLOR || shader == POSITION_TEX_COLOR || shader == POSITION_COLOR_TEX; }

    // ---- Tesselator and BufferBuilder ----
    private static final Map<Tesselator, GuiImmediateBuilder> BUILDERS = new WeakHashMap<>();

    /** Tesselator.getBuilder(): each Tesselator had its own builder. */
    public static BufferBuilder builder(Tesselator t) {
        return BUILDERS.computeIfAbsent(t, k -> new GuiImmediateBuilder());
    }

    /** new BufferBuilder(capacity). */
    public static BufferBuilder newBuilder(int capacity) { return new GuiImmediateBuilder(); }

    /** Tesselator.end(): ends its builder and draws it. */
    public static void tesselatorEnd(Tesselator t) { drawWithShader(end(builder(t))); }

    public static void begin(BufferBuilder b, VertexFormat.Mode mode, VertexFormat format) {
        own(b).mesh.begin(GuiImmediateMesh.mode(mode.name()), format.contains(VertexFormatElement.UV0), format.contains(VertexFormatElement.COLOR));
    }

    public static GuiRenderedBuffer end(BufferBuilder b) { return new GuiRenderedBuffer(own(b).mesh.end()); }

    /** endOrDiscardIfEmpty(): null when nothing was built. */
    public static GuiRenderedBuffer endOrDiscardIfEmpty(BufferBuilder b) {
        GuiImmediateMesh mesh = own(b).mesh;
        if (mesh.vertexCount() == 0) { mesh.discard(); return null; }
        return new GuiRenderedBuffer(mesh.end());
    }

    public static boolean building(BufferBuilder b) { return own(b).mesh.building(); }
    public static void discard(BufferBuilder b) { own(b).mesh.discard(); }

    private static GuiImmediateBuilder own(BufferBuilder b) {
        if (b instanceof GuiImmediateBuilder g) return g;
        throw new UnsupportedOperationException("UniversalCraft: an old mod began or ended a BufferBuilder that the game made; only the Tesselator's builder is translated");
    }

    // ---- BufferUploader ----
    public static void drawWithShader(GuiRenderedBuffer buffer) { record(buffer.mesh); }

    /** BufferUploader.draw(buffer) drew with the shader already bound: the same in a GUI. */
    public static void draw(GuiRenderedBuffer buffer) { record(buffer.mesh); }

    /** How a texture is set up for drawing (replaced by tests, which have no texture manager). */
    static java.util.function.Function<ResourceLocation, TextureSetup> TEXTURES =
            id -> TextureSetup.singleTexture(Minecraft.getInstance().getTextureManager().getTexture(id).getTextureView());

    static void record(GuiImmediateMesh mesh) {
        GuiGraphics g = frame;
        if (g == null) throw new IllegalStateException("UniversalCraft: an old mod drew with Tesselator outside a screen or the HUD; only GUI drawing is translated");
        if (shader == NONE) throw new UnsupportedOperationException("UniversalCraft: an old mod drew in a GUI with a shader that has no GUI pipeline (only position, position-colour and position-texture shaders have)");
        int[] quads = mesh.quads();
        if (quads.length == 0) return;
        boolean textured = textured(shader), coloured = coloured(shader) && mesh.hasColor();
        RenderPipeline pipeline = textured ? GuiBlend.textured() : GuiBlend.untextured();
        TextureSetup textures = TextureSetup.noTexture();
        if (textured) {
            ResourceLocation id = GuiScreens.lastShaderTexture();
            if (id == null) throw new IllegalStateException("UniversalCraft: an old mod drew a textured GUI quad without setting a shader texture");
            textures = TEXTURES.apply(id);
        }
        state(g).submitGuiElement(element(pipeline, textures, correction(g), mesh, quads, textured, coloured, scissor(g)));
    }

    /** The quads as a GUI element: positions, texture coordinates if textured, colours times the shader colour. */
    static Quads element(RenderPipeline pipeline, TextureSetup textures, Matrix3x2f pose, GuiImmediateMesh mesh, int[] quads,
                         boolean textured, boolean coloured, ScreenRectangle scissor) {
        int n = quads.length;
        float[] xy = new float[2 * n], uv = textured ? new float[2 * n] : null;
        int[] colors = new int[n];
        for (int i = 0; i < n; i++) {
            int v = quads[i];
            xy[2 * i] = mesh.x(v);
            xy[2 * i + 1] = mesh.y(v);
            if (textured) { uv[2 * i] = mesh.u(v); uv[2 * i + 1] = mesh.v(v); }
            colors[i] = GuiDraw.tinted(coloured ? mesh.colorAt(v) : GuiImmediateMesh.WHITE);
        }
        return new Quads(pipeline, textures, pose, xy, uv, colors, scissor, bounds(pose, xy, scissor));
    }

    static ScreenRectangle bounds(Matrix3x2f pose, float[] xy, ScreenRectangle scissor) {
        float x0 = Float.POSITIVE_INFINITY, y0 = Float.POSITIVE_INFINITY, x1 = Float.NEGATIVE_INFINITY, y1 = Float.NEGATIVE_INFINITY;
        Vector2f p = new Vector2f();
        for (int i = 0; i < xy.length; i += 2) {
            pose.transformPosition(xy[i], xy[i + 1], p);
            x0 = Math.min(x0, p.x); y0 = Math.min(y0, p.y); x1 = Math.max(x1, p.x); y1 = Math.max(y1, p.y);
        }
        int left = (int) Math.floor(x0), top = (int) Math.floor(y0);
        ScreenRectangle r = new ScreenRectangle(left, top, (int) Math.ceil(x1) - left, (int) Math.ceil(y1) - top);
        return scissor != null ? scissor.intersection(r) : r;
    }

    /** What the game has added to the GUI pose beyond what the mod's own PoseStack (GuiPose) holds. */
    static Matrix3x2f correction(GuiGraphics g) {
        Matrix3x2f mod = GuiPose.project(GuiPose.of(g).last().pose());
        Matrix3x2f flat = new Matrix3x2f(g.pose());
        if (Math.abs(mod.determinant()) < 1e-12f) return flat;
        return flat.mul(mod.invert());
    }

    /** One old immediate-mode draw, recorded as a GUI element. */
    record Quads(RenderPipeline pipeline, TextureSetup textureSetup, Matrix3x2f pose, float[] xy, float[] uv, int[] colors,
                 ScreenRectangle scissorArea, ScreenRectangle bounds) implements GuiElementRenderState {
        @Override
        public void buildVertices(VertexConsumer consumer) {
            for (int i = 0; i < colors.length; i++) {
                VertexConsumer v = consumer.addVertexWith2DPose(pose, xy[2 * i], xy[2 * i + 1]);
                if (uv != null) v.setUv(uv[2 * i], uv[2 * i + 1]);
                v.setColor(colors[i]);
            }
        }
    }

    // ---- the GuiGraphics' private render state and scissor, found by their types (names differ between mappings) ----
    private static Field stateField, scissorField, stackField;

    static GuiRenderState state(GuiGraphics g) {
        try {
            resolve();
            return (GuiRenderState) stateField.get(g);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The scissor area the GuiGraphics gives its own draws now (ScissorStack.peek()). */
    static ScreenRectangle scissor(GuiGraphics g) {
        try {
            resolve();
            Deque<?> stack = (Deque<?>) stackField.get(scissorField.get(g));
            return (ScreenRectangle) stack.peekLast();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static synchronized void resolve() {
        if (stackField != null) return;
        for (Field f : GuiGraphics.class.getDeclaredFields()) {
            if (f.getType() == GuiRenderState.class) stateField = f;
            else if (f.getType().getDeclaringClass() == GuiGraphics.class)
                for (Field inner : f.getType().getDeclaredFields())
                    if (inner.getType() == Deque.class) { scissorField = f; stackField = inner; }
        }
        if (stateField == null || stackField == null) throw new IllegalStateException("UniversalCraft: GuiGraphics has no render state or scissor stack");
        stateField.setAccessible(true);
        scissorField.setAccessible(true);
        stackField.setAccessible(true);
    }
}
