package dev.universalcraft.core;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.universalcraft.shim.Gui3TestAccess;
import dev.universalcraft.shim.GuiDraw;
import dev.universalcraft.shim.GuiImmediate;
import dev.universalcraft.shim.GuiImmediateMesh;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.BlitRenderState;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Handle;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Immediate-mode GUI drawing and the blend function as 1.20.1 code did them, translated by gui3.rules (written here
 * with Mojang's names, which the tests run under) and run against the real 1.21.10 GUI classes.
 */
class Gui3Test {
    private static final String TESS = "com/mojang/blaze3d/vertex/Tesselator", BB = "com/mojang/blaze3d/vertex/BufferBuilder",
            RS = "com/mojang/blaze3d/systems/RenderSystem", GR = "net/minecraft/client/renderer/GameRenderer",
            MODE = "com/mojang/blaze3d/vertex/VertexFormat$Mode", FMT = "com/mojang/blaze3d/vertex/VertexFormat",
            DVF = "com/mojang/blaze3d/vertex/DefaultVertexFormat", VC = "com/mojang/blaze3d/vertex/VertexConsumer",
            GG = "net/minecraft/client/gui/GuiGraphics", POSE = "com/mojang/blaze3d/vertex/PoseStack",
            RB = "dev/universalcraft/shim/GuiRenderedBuffer", PROGRAM = "com/mojang/blaze3d/opengl/GlProgram",
            SF = "com/mojang/blaze3d/platform/SourceFactor", DF = "com/mojang/blaze3d/platform/DestFactor",
            RL = "net/minecraft/resources/ResourceLocation";
    private static final String[] RULES = {
            "class com/mojang/blaze3d/vertex/BufferBuilder$RenderedBuffer " + RB,
            "call " + TESS + ".getBuilder()L" + BB + "; GuiImmediate.builder",
            "call " + BB + ".begin(L" + MODE + ";L" + FMT + ";)V GuiImmediate.begin",
            "call " + BB + ".end()L" + RB + "; GuiImmediate.end",
            "call com/mojang/blaze3d/vertex/BufferUploader.drawWithShader(L" + RB + ";)V GuiImmediate.drawWithShader",
            "call " + RS + ".setShader(Ljava/util/function/Supplier;)V GuiImmediate.setShader",
            "call " + GR + ".getPositionTexShader()L" + PROGRAM + "; GuiImmediate.positionTexShader",
            "call " + RS + ".setShaderTexture(IL" + RL + ";)V GuiScreens.shaderTexture",
            "call " + RS + ".setShaderColor(FFFF)V GuiDraw.shaderColor",
            "call " + GG + ".pose()L" + POSE + "; GuiDraw.pose",
            "class com/mojang/blaze3d/platform/GlStateManager$SourceFactor " + SF,
            "class com/mojang/blaze3d/platform/GlStateManager$DestFactor " + DF,
            "call " + RS + ".blendFuncSeparate(L" + SF + ";L" + DF + ";L" + SF + ";L" + DF + ";)V GuiBlend.blendFuncSeparate",
            "call " + RS + ".defaultBlendFunc()V GuiBlend.defaultBlendFunc",
    };
    private static final String[] GAME = {GG, POSE, TESS, BB, RS, GR, MODE, FMT, DVF, VC, SF, DF, RL, "java/lang/Object"};

    @BeforeAll
    static void startGame() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        Gui3TestAccess.textures(id -> TextureSetup.noTexture());
    }

    /** Old code as a Consumer of Object[] {graphics, ...}, translated by RULES; also answers the translated class. */
    @SuppressWarnings("unchecked")
    static Consumer<Object[]> translate(Consumer<MethodVisitor> code, List<String> innerClasses, byte[][] translated) throws Exception {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS | ClassWriter.COMPUTE_FRAMES);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "test/OldGui", null, "java/lang/Object", new String[] {"java/util/function/Consumer"});
        for (String inner : innerClasses)
            w.visitInnerClass(inner, inner.substring(0, inner.lastIndexOf('$')), inner.substring(inner.lastIndexOf('$') + 1), Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_FINAL | Opcodes.ACC_ENUM);
        MethodVisitor init = w.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        init.visitCode();
        init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        init.visitInsn(Opcodes.RETURN);
        init.visitMaxs(0, 0);
        init.visitEnd();
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC, "accept", "(Ljava/lang/Object;)V", null, null);
        m.visitCode();
        code.accept(m);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();
        byte[] mod = w.toByteArray();
        Rules r = Rules.of(RULES);
        r.source("1.20.1");
        Map<String, ClassInfo> all = new HashMap<>();
        for (String game : GAME) {
            try (var in = Gui3Test.class.getClassLoader().getResourceAsStream(game + ".class")) {
                ClassInfo c = ClassInfo.read(in.readAllBytes());
                all.put(c.name, c);
            }
        }
        byte[] renamed = r.classes(mod, all);
        ClassInfo info = ClassInfo.read(renamed);
        all.put(info.name, info);
        byte[] out = r.members(renamed, new Universe(List.of(all)));
        if (translated != null) translated[0] = out;
        ClassLoader loader = new ClassLoader(Gui3Test.class.getClassLoader()) {
            @Override protected Class<?> findClass(String name) { return defineClass(name, out, 0, out.length); }
        };
        return (Consumer<Object[]>) loader.loadClass("test.OldGui").getConstructor().newInstance();
    }

    private static void graphicsArg(MethodVisitor m) {
        m.visitVarInsn(Opcodes.ALOAD, 1);
        m.visitTypeInsn(Opcodes.CHECKCAST, "[Ljava/lang/Object;");
        m.visitInsn(Opcodes.ICONST_0);
        m.visitInsn(Opcodes.AALOAD);
        m.visitTypeInsn(Opcodes.CHECKCAST, GG);
    }

    private static List<GuiElementRenderState> elements(GuiRenderState s) {
        List<GuiElementRenderState> out = new ArrayList<>();
        s.forEachElement(out::add, GuiRenderState.TraverseRange.ALL);
        return out;
    }

    /** Builds an element's vertices into a list of {x, y, u, v, argb}. */
    private static List<float[]> vertices(GuiElementRenderState e) {
        List<float[]> out = new ArrayList<>();
        e.buildVertices(new VertexConsumer() {
            @Override public VertexConsumer addVertex(float x, float y, float z) { out.add(new float[] {x, y, 0, 0, 0}); return this; }
            @Override public VertexConsumer setColor(int r, int g, int b, int a) { return setColor(a << 24 | r << 16 | g << 8 | b); }
            @Override public VertexConsumer setColor(int argb) { out.get(out.size() - 1)[4] = Float.intBitsToFloat(argb); return this; }
            @Override public VertexConsumer setUv(float u, float v) { float[] l = out.get(out.size() - 1); l[2] = u; l[3] = v; return this; }
            @Override public VertexConsumer setUv1(int u, int v) { return this; }
            @Override public VertexConsumer setUv2(int u, int v) { return this; }
            @Override public VertexConsumer setNormal(float x, float y, float z) { return this; }
        });
        return out;
    }

    private static int argb(float[] vertex) { return Float.floatToRawIntBits(vertex[4]); }

    @Test
    void tinkersFluidTankQuadIsRecordedAsATexturedGuiQuad() throws Exception {
        // As GuiUtil.renderTiledTextureAtlas does it, after the game has moved the GUI pose by (100, 50):
        //   RenderSystem.setShader(GameRenderer::getPositionTexShader); RenderSystem.setShaderTexture(0, atlas);
        //   RenderSystem.setShaderColor(1, 0.5, 1, 1);
        //   PoseStack pose = g.pose(); pose.translate(10, 20, 0);
        //   BufferBuilder b = Tesselator.getInstance().getBuilder(); b.begin(QUADS, POSITION_TEX);
        //   b.addVertex(pose.last().pose(), x, y, 100).setUv(u, v) for the four corners of (1, 2)-(17, 18)
        //   BufferUploader.drawWithShader(b.end()); RenderSystem.setShaderColor(1, 1, 1, 1)
        Handle metafactory = new Handle(Opcodes.H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory", "metafactory",
                "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodHandle;Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/CallSite;", false);
        Consumer<Object[]> screen = translate(m -> {
            m.visitInvokeDynamicInsn("get", "()Ljava/util/function/Supplier;", metafactory, Type.getType("()Ljava/lang/Object;"),
                    new Handle(Opcodes.H_INVOKESTATIC, GR, "getPositionTexShader", "()L" + PROGRAM + ";", false), Type.getType("()L" + PROGRAM + ";"));
            m.visitMethodInsn(Opcodes.INVOKESTATIC, RS, "setShader", "(Ljava/util/function/Supplier;)V", false);
            m.visitInsn(Opcodes.ICONST_0);
            m.visitLdcInsn("minecraft");
            m.visitLdcInsn("textures/atlas/blocks.png");
            m.visitMethodInsn(Opcodes.INVOKESTATIC, RL, "fromNamespaceAndPath", "(Ljava/lang/String;Ljava/lang/String;)L" + RL + ";", false);
            m.visitMethodInsn(Opcodes.INVOKESTATIC, RS, "setShaderTexture", "(IL" + RL + ";)V", false);
            m.visitLdcInsn(1f); m.visitLdcInsn(0.5f); m.visitLdcInsn(1f); m.visitLdcInsn(1f);
            m.visitMethodInsn(Opcodes.INVOKESTATIC, RS, "setShaderColor", "(FFFF)V", false);
            graphicsArg(m);
            m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, GG, "pose", "()L" + POSE + ";", false);
            m.visitVarInsn(Opcodes.ASTORE, 2);
            m.visitVarInsn(Opcodes.ALOAD, 2);
            m.visitLdcInsn(10f); m.visitLdcInsn(20f); m.visitLdcInsn(0f);
            m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, POSE, "translate", "(FFF)V", false);
            // Tesselator.getInstance() needs the client to have made it (native memory): a null Tesselator stands in
            m.visitInsn(Opcodes.ACONST_NULL);
            m.visitTypeInsn(Opcodes.CHECKCAST, TESS);
            m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, TESS, "getBuilder", "()L" + BB + ";", false);
            m.visitVarInsn(Opcodes.ASTORE, 3);
            m.visitVarInsn(Opcodes.ALOAD, 3);
            m.visitFieldInsn(Opcodes.GETSTATIC, MODE, "QUADS", "L" + MODE + ";");
            m.visitFieldInsn(Opcodes.GETSTATIC, DVF, "POSITION_TEX", "L" + FMT + ";");
            m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, BB, "begin", "(L" + MODE + ";L" + FMT + ";)V", false);
            float[][] corners = {{1, 18, 0, 1}, {17, 18, 1, 1}, {17, 2, 1, 0}, {1, 2, 0, 0}};
            for (float[] c : corners) {
                m.visitVarInsn(Opcodes.ALOAD, 3);
                m.visitVarInsn(Opcodes.ALOAD, 2);
                m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, POSE, "last", "()L" + POSE + "$Pose;", false);
                m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, POSE + "$Pose", "pose", "()Lorg/joml/Matrix4f;", false);
                m.visitLdcInsn(c[0]); m.visitLdcInsn(c[1]); m.visitLdcInsn(100f);
                m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, BB, "addVertex", "(Lorg/joml/Matrix4f;FFF)L" + VC + ";", false);
                m.visitLdcInsn(c[2]); m.visitLdcInsn(c[3]);
                m.visitMethodInsn(Opcodes.INVOKEINTERFACE, VC, "setUv", "(FF)L" + VC + ";", true);
                m.visitInsn(Opcodes.POP);
            }
            m.visitVarInsn(Opcodes.ALOAD, 3);
            m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, BB, "end", "()Lcom/mojang/blaze3d/vertex/BufferBuilder$RenderedBuffer;", false);
            m.visitMethodInsn(Opcodes.INVOKESTATIC, "com/mojang/blaze3d/vertex/BufferUploader", "drawWithShader", "(Lcom/mojang/blaze3d/vertex/BufferBuilder$RenderedBuffer;)V", false);
            m.visitLdcInsn(1f); m.visitLdcInsn(1f); m.visitLdcInsn(1f); m.visitLdcInsn(1f);
            m.visitMethodInsn(Opcodes.INVOKESTATIC, RS, "setShaderColor", "(FFFF)V", false);
        }, List.of(), null);
        GuiRenderState state = new GuiRenderState();
        GuiGraphics g = GuiRulesTest.graphics(state);
        g.pose().translate(100, 50);
        GuiImmediate.frame(g);
        try {
            screen.accept(new Object[] {g});
        } finally {
            GuiImmediate.endFrame();
        }
        List<GuiElementRenderState> drawn = elements(state);
        assertEquals(1, drawn.size());
        assertEquals(RenderPipelines.GUI_TEXTURED, drawn.get(0).pipeline());
        List<float[]> v = vertices(drawn.get(0));
        assertEquals(4, v.size());
        // corners moved by the mod's translation (10, 20) and the game's (100, 50); depth dropped
        assertArrayEquals(new float[] {111, 88, 0, 1}, java.util.Arrays.copyOf(v.get(0), 4), 1e-4f);
        assertArrayEquals(new float[] {127, 72, 1, 0}, java.util.Arrays.copyOf(v.get(2), 4), 1e-4f);
        assertEquals(0xFFFF80FF, argb(v.get(0))); // the shader colour tints the texture
        assertEquals(new net.minecraft.client.gui.navigation.ScreenRectangle(111, 72, 16, 16), drawn.get(0).bounds());
    }

    @Test
    void drawingOutsideAGuiFrameFailsLoudly() {
        GuiImmediate.endFrame();
        GuiImmediateMesh mesh = new GuiImmediateMesh();
        mesh.begin(GuiImmediateMesh.QUADS, false, false);
        for (int i = 0; i < 4; i++) mesh.addVertex(i, i, 0);
        GuiImmediate.positionTexShader();
        assertThrows(IllegalStateException.class, () -> invokeRecord(mesh));
    }

    private static void invokeRecord(GuiImmediateMesh mesh) throws Throwable {
        var m = GuiImmediate.class.getDeclaredMethod("record", GuiImmediateMesh.class);
        m.setAccessible(true);
        try {
            m.invoke(null, mesh);
        } catch (java.lang.reflect.InvocationTargetException e) {
            throw e.getCause();
        }
    }

    @Test
    void trianglesBecomeQuadsThatRepeatACornerAndLinesAreRefused() {
        GuiImmediateMesh mesh = new GuiImmediateMesh();
        mesh.begin(GuiImmediateMesh.mode("TRIANGLE_FAN"), true, true);
        for (int i = 0; i < 5; i++) { mesh.addVertex(i, 0, 0); mesh.uv(i, i); mesh.argb(0xFF000000 | i); }
        GuiImmediateMesh done = mesh.end();
        assertArrayEquals(new int[] {0, 1, 2, 2, 0, 2, 3, 3, 0, 3, 4, 4}, done.quads());
        assertEquals(0xFF000003, done.colorAt(3));
        assertFalse(mesh.building());
        GuiImmediateMesh plain = new GuiImmediateMesh();
        plain.begin(GuiImmediateMesh.QUADS, false, false);
        plain.addVertex(0, 0, 0);
        plain.uv(5, 5); // POSITION format: ignored, as the old buffer ignored elements its format lacked
        plain.argb(0);
        GuiImmediateMesh p = plain.end();
        assertEquals(0, p.u(0));
        assertEquals(GuiImmediateMesh.WHITE, p.colorAt(0));
        assertThrows(UnsupportedOperationException.class, () -> GuiImmediateMesh.mode("DEBUG_LINES"));
    }

    @Test
    void theInvertingBlendOfTheAttackIndicatorPicksTheCrosshairPipeline() throws Exception {
        // RenderSystem.blendFuncSeparate(ONE_MINUS_DST_COLOR, ONE_MINUS_SRC_COLOR, ONE, ZERO), as Mantle's offhand indicator
        String oldSf = "com/mojang/blaze3d/platform/GlStateManager$SourceFactor", oldDf = "com/mojang/blaze3d/platform/GlStateManager$DestFactor";
        byte[][] out = new byte[1][];
        Consumer<Object[]> hud = translate(m -> {
            m.visitFieldInsn(Opcodes.GETSTATIC, oldSf, "ONE_MINUS_DST_COLOR", "L" + oldSf + ";");
            m.visitFieldInsn(Opcodes.GETSTATIC, oldDf, "ONE_MINUS_SRC_COLOR", "L" + oldDf + ";");
            m.visitFieldInsn(Opcodes.GETSTATIC, oldSf, "ONE", "L" + oldSf + ";");
            m.visitFieldInsn(Opcodes.GETSTATIC, oldDf, "ZERO", "L" + oldDf + ";");
            m.visitMethodInsn(Opcodes.INVOKESTATIC, RS, "blendFuncSeparate", "(L" + oldSf + ";L" + oldDf + ";L" + oldSf + ";L" + oldDf + ";)V", false);
        }, List.of(oldSf, oldDf), out);
        // the mod's InnerClasses entries for the replaced enums are gone, so GlStateManager is no longer named
        ClassNode n = new ClassNode();
        new ClassReader(out[0]).accept(n, 0);
        assertTrue(n.innerClasses.isEmpty());
        assertFalse(new String(out[0], java.nio.charset.StandardCharsets.ISO_8859_1).contains("GlStateManager"));
        try {
            hud.accept(new Object[] {null});
            assertEquals(RenderPipelines.CROSSHAIR, dev.universalcraft.shim.GuiBlend.textured());
            assertEquals(RenderPipelines.GUI_INVERT, dev.universalcraft.shim.GuiBlend.untextured());
        } finally {
            dev.universalcraft.shim.GuiBlend.defaultBlendFunc();
        }
        assertEquals(RenderPipelines.GUI_TEXTURED, dev.universalcraft.shim.GuiBlend.textured());
    }
    @Test
    void aBlendWithNoGuiPipelineIsRefusedWhenDrawn() {
        dev.universalcraft.shim.GuiBlend.blendFuncGl(0x302, 1); // SRC_ALPHA, ONE: additive
        try {
            assertThrows(UnsupportedOperationException.class, dev.universalcraft.shim.GuiBlend::textured);
            // only the colour factors matter: the default colour blend with other alpha factors is the default
            dev.universalcraft.shim.GuiBlend.blendFuncSeparateGl(0x302, 0x303, 1, 0);
            assertEquals(RenderPipelines.GUI_TEXTURED, dev.universalcraft.shim.GuiBlend.textured());
        } finally {
            dev.universalcraft.shim.GuiBlend.defaultBlendFunc();
        }
    }
}
