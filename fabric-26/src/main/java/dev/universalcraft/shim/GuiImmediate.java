package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.backend.opengl.GlProgram;
import java.lang.reflect.Field;
import java.util.Deque;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;

/**
 * GuiImmediate for 26.4: the same translation (see the 1.21.10 class), recording into the GuiGraphicsExtractor of the
 * frame being extracted. Tesselator is GuiTesselator here (gui3-26.rules); its mode is a PrimitiveTopology.
 */
public final class GuiImmediate {
    private GuiImmediate() {}

    private static GuiGraphicsExtractor frame;

    public static void frame(GuiGraphicsExtractor g) {
        frame = g;
        GuiBlend.reset();
    }

    public static void endFrame() { frame = null; }

    static final int NONE = 0, POSITION = 1, POSITION_COLOR = 2, POSITION_TEX = 3, POSITION_TEX_COLOR = 4, POSITION_COLOR_TEX = 5;
    private static int asked, shader;

    public static GlProgram positionShader() { asked = POSITION; return null; }
    public static GlProgram positionColorShader() { asked = POSITION_COLOR; return null; }
    public static GlProgram positionTexShader() { asked = POSITION_TEX; return null; }
    public static GlProgram positionTexColorShader() { asked = POSITION_TEX_COLOR; return null; }
    public static GlProgram positionColorTexShader() { asked = POSITION_COLOR_TEX; return null; }

    public static void setShader(Supplier<?> supplier) {
        asked = NONE;
        Object program = supplier.get();
        shader = program == null ? asked : NONE;
        asked = NONE;
    }

    static boolean textured(int shader) { return shader >= POSITION_TEX; }
    static boolean coloured(int shader) { return shader == POSITION_COLOR || shader == POSITION_TEX_COLOR || shader == POSITION_COLOR_TEX; }

    public static BufferBuilder builder(GuiTesselator t) { return t.getBuilder(); }

    public static BufferBuilder newBuilder(int capacity) { return new GuiImmediateBuilder(); }

    public static void tesselatorEnd(GuiTesselator t) { t.end(); }

    public static void begin(BufferBuilder b, PrimitiveTopology mode, VertexFormat format) {
        own(b).mesh.begin(GuiImmediateMesh.mode(mode.name()), format.contains("UV0"), format.contains("Color"));
    }

    public static GuiRenderedBuffer end(BufferBuilder b) { return new GuiRenderedBuffer(own(b).mesh.end()); }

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

    public static void drawWithShader(GuiRenderedBuffer buffer) { record(buffer.mesh); }

    public static void draw(GuiRenderedBuffer buffer) { record(buffer.mesh); }

    static void record(GuiImmediateMesh mesh) {
        GuiGraphicsExtractor g = frame;
        if (g == null) throw new IllegalStateException("UniversalCraft: an old mod drew with Tesselator outside a screen or the HUD; only GUI drawing is translated");
        if (shader == NONE) throw new UnsupportedOperationException("UniversalCraft: an old mod drew in a GUI with a shader that has no GUI pipeline (only position, position-colour and position-texture shaders have)");
        int[] quads = mesh.quads();
        if (quads.length == 0) return;
        boolean textured = textured(shader), coloured = coloured(shader) && mesh.hasColor();
        GuiPipeline pipeline = textured ? GuiBlend.textured() : GuiBlend.untextured();
        TextureSetup textures = TextureSetup.noTexture();
        if (textured) {
            Identifier id = GuiScreens.lastShaderTexture();
            if (id == null) throw new IllegalStateException("UniversalCraft: an old mod drew a textured GUI quad without setting a shader texture");
            TextureHandle t = Minecraft.getInstance().getTextureManager().getTexture(id);
            textures = TextureSetup.singleTexture(t.textureView(), t.sampler());
        }
        state(g).addGuiElement(element(pipeline, textures, correction(g), mesh, quads, textured, coloured, scissor(g)));
    }

    static Quads element(GuiPipeline pipeline, TextureSetup textures, Matrix3x2f pose, GuiImmediateMesh mesh, int[] quads,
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

    static Matrix3x2f correction(GuiGraphicsExtractor g) {
        Matrix3x2f mod = GuiPose.project(GuiPose.of(g).last().pose());
        Matrix3x2f flat = new Matrix3x2f(g.pose());
        if (Math.abs(mod.determinant()) < 1e-12f) return flat;
        return flat.mul(mod.invert());
    }

    record Quads(GuiPipeline pipeline, TextureSetup textureSetup, Matrix3x2f pose, float[] xy, float[] uv, int[] colors,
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

    private static Field stateField, scissorField, stackField;

    static GuiRenderState state(GuiGraphicsExtractor g) {
        try {
            resolve();
            return (GuiRenderState) stateField.get(g);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    static ScreenRectangle scissor(GuiGraphicsExtractor g) {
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
        for (Field f : GuiGraphicsExtractor.class.getDeclaredFields()) {
            if (f.getType() == GuiRenderState.class) stateField = f;
            else if (f.getType().getDeclaringClass() == GuiGraphicsExtractor.class)
                for (Field inner : f.getType().getDeclaredFields())
                    if (inner.getType() == Deque.class) { scissorField = f; stackField = inner; }
        }
        if (stateField == null || stackField == null) throw new IllegalStateException("UniversalCraft: GuiGraphicsExtractor has no render state or scissor stack");
        stateField.setAccessible(true);
        scissorField.setAccessible(true);
        stackField.setAccessible(true);
    }
}
