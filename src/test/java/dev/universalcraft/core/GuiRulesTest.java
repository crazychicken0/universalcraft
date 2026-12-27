package dev.universalcraft.core;

import com.mojang.blaze3d.font.GlyphInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.universalcraft.shim.GuiDraw;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GlyphSource;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.gui.font.glyphs.EffectGlyph;
import net.minecraft.client.gui.render.state.ColoredRectangleRenderState;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.gui.render.state.GuiTextRenderState;
import net.minecraft.server.Bootstrap;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;
import org.joml.Quaternionf;
import org.joml.Vector2f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Old GUI code, written as 1.20.1 compiled it, translated by the GUI rules and run against the real 1.21.10
 * GuiGraphics: what it records is what the game would draw. The rules are those of gui.rules with Mojang's names
 * (the tests run under them); `Dev rules` checks the intermediary ones against the game.
 */
class GuiRulesTest {
    private static final String GG = "net/minecraft/client/gui/GuiGraphics", POSE = "com/mojang/blaze3d/vertex/PoseStack",
            FONT = "net/minecraft/client/gui/Font", MOD = "test/OldScreen";
    private static final String[] RULES = {
            "call " + GG + ".pose()L" + POSE + "; GuiDraw.pose",
            "call " + GG + ".fill(IIIIII)V GuiDraw.fillZ",
            "call " + GG + ".setColor(FFFF)V GuiDraw.setColor",
            "call " + GG + ".flush()V GuiDraw.flush",
            "call " + GG + ".drawString(L" + FONT + ";Ljava/lang/String;IIIZ)I GuiDraw.stringShadow",
            "<1.21.6 call " + GG + ".drawCenteredString(L" + FONT + ";Ljava/lang/String;III)V GuiDraw.centered",
    };

    @BeforeAll
    static void startGame() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    /** A GuiGraphics recording into {@code state}, built without a running client (its constructor needs atlases). */
    static GuiGraphics graphics(GuiRenderState state) throws Exception {
        Field f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        GuiGraphics g = (GuiGraphics) ((sun.misc.Unsafe) f.get(null)).allocateInstance(GuiGraphics.class);
        set(g, "pose", new Matrix3x2fStack(16));
        set(g, "guiRenderState", state);
        Class<?> scissors = Class.forName(GuiGraphics.class.getName() + "$ScissorStack");
        var c = scissors.getDeclaredConstructor();
        c.setAccessible(true);
        set(g, "scissorStack", c.newInstance());
        return g;
    }

    private static void set(Object o, String name, Object value) throws Exception {
        Field f = GuiGraphics.class.getDeclaredField(name);
        f.setAccessible(true);
        f.set(o, value);
    }

    /** Every glyph 6 wide. */
    static Font font() {
        BakedGlyph glyph = new BakedGlyph() {
            @Override public GlyphInfo info() { return GlyphInfo.simple(6); }
            @Override public net.minecraft.client.gui.font.TextRenderable createGlyph(float x, float y, int color, int shadow, net.minecraft.network.chat.Style s, float bold, float shadowOffset) { return null; }
        };
        GlyphSource source = new GlyphSource() {
            @Override public BakedGlyph getGlyph(int cp) { return glyph; }
            @Override public BakedGlyph getRandomGlyph(net.minecraft.util.RandomSource r, int w) { return glyph; }
        };
        return new Font(new Font.Provider() {
            @Override public GlyphSource glyphs(net.minecraft.network.chat.FontDescription d) { return source; }
            @Override public EffectGlyph effect() { return null; }
        });
    }

    /** The old screen code, translated, as a callable. */
    @SuppressWarnings("unchecked")
    static Consumer<Object[]> translate(String version, Consumer<MethodVisitor> code) throws Exception {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS | ClassWriter.COMPUTE_FRAMES);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, MOD, null, "java/lang/Object", new String[] {"java/util/function/Consumer"});
        MethodVisitor init = w.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        init.visitCode();
        init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        init.visitInsn(Opcodes.RETURN);
        init.visitMaxs(0, 0);
        init.visitEnd();
        // accept(Object[] {graphics, font, result int[]})
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC, "accept", "(Ljava/lang/Object;)V", null, null);
        m.visitCode();
        code.accept(m);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();
        byte[] mod = w.toByteArray();
        Rules r = Rules.of(RULES);
        r.source(version);
        Map<String, ClassInfo> all = new HashMap<>();
        ClassInfo info = ClassInfo.read(mod);
        all.put(info.name, info);
        for (String game : new String[] {GG, POSE, FONT, "java/lang/Object"}) {
            try (var in = GuiRulesTest.class.getClassLoader().getResourceAsStream(game + ".class")) {
                ClassInfo c = ClassInfo.read(in.readAllBytes());
                all.put(c.name, c);
            }
        }
        byte[] out = r.members(mod, new Universe(List.of(all)));
        if (Boolean.getBoolean("gui.dump")) {
            org.objectweb.asm.tree.ClassNode n = new org.objectweb.asm.tree.ClassNode();
            new org.objectweb.asm.ClassReader(out).accept(n, 0);
            for (var mn : n.methods) for (var insn : mn.instructions)
                if (insn instanceof org.objectweb.asm.tree.MethodInsnNode i) System.out.println("CALL " + i.owner + "." + i.name + i.desc);
            System.out.println("USED " + r.used);
        }
        ClassLoader loader = new ClassLoader(GuiRulesTest.class.getClassLoader()) {
            @Override protected Class<?> findClass(String name) { return defineClass(name, out, 0, out.length); }
        };
        return (Consumer<Object[]>) loader.loadClass("test.OldScreen").getConstructor().newInstance();
    }

    private static void graphicsArg(MethodVisitor m) { arg(m, 0, GG); }

    private static void arg(MethodVisitor m, int i, String type) {
        m.visitVarInsn(Opcodes.ALOAD, 1);
        m.visitTypeInsn(Opcodes.CHECKCAST, "[Ljava/lang/Object;");
        m.visitIntInsn(Opcodes.BIPUSH, i);
        m.visitInsn(Opcodes.AALOAD);
        m.visitTypeInsn(Opcodes.CHECKCAST, type);
    }

    private static void ints(MethodVisitor m, int... values) { for (int v : values) m.visitLdcInsn(v); }

    /** Keeps the text the graphics submit (the game would lay it out with real glyphs first). */
    static final class Texts extends GuiRenderState {
        final List<GuiTextRenderState> texts = new ArrayList<>();
        @Override public void submitText(GuiTextRenderState t) { texts.add(t); }
    }

    private static List<GuiElementRenderState> elements(GuiRenderState s) {
        List<GuiElementRenderState> out = new ArrayList<>();
        s.forEachElement(out::add, GuiRenderState.TraverseRange.ALL);
        return out;
    }

    @Test
    void poseStackTranslationAndOldFillWithZReachTheRecordedRectangle() throws Exception {
        // g.pose().pushPose(); g.pose().translate(10, 20, 300); g.fill(1, 2, 5, 6, 100, 0x80FF0000);
        // g.setColor(0.5, 1, 1, 1); g.fill(0, 0, 1, 1, 0, 0xFFFFFFFF); g.setColor(1, 1, 1, 1); g.pose().popPose(); g.flush();
        Consumer<Object[]> screen = translate("1.20.1", m -> {
            graphicsArg(m);
            m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, GG, "pose", "()L" + POSE + ";", false);
            m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, POSE, "pushPose", "()V", false);
            graphicsArg(m);
            m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, GG, "pose", "()L" + POSE + ";", false);
            m.visitLdcInsn(10f); m.visitLdcInsn(20f); m.visitLdcInsn(300f);
            m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, POSE, "translate", "(FFF)V", false);
            graphicsArg(m);
            ints(m, 1, 2, 5, 6, 100, 0x80FF0000);
            m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, GG, "fill", "(IIIIII)V", false);
            graphicsArg(m);
            m.visitLdcInsn(0.5f); m.visitLdcInsn(1f); m.visitLdcInsn(1f); m.visitLdcInsn(1f);
            m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, GG, "setColor", "(FFFF)V", false);
            graphicsArg(m);
            ints(m, 0, 0, 1, 1, 0, 0xFFFFFFFF);
            m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, GG, "fill", "(IIIIII)V", false);
            graphicsArg(m);
            m.visitLdcInsn(1f); m.visitLdcInsn(1f); m.visitLdcInsn(1f); m.visitLdcInsn(1f);
            m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, GG, "setColor", "(FFFF)V", false);
            graphicsArg(m);
            m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, GG, "pose", "()L" + POSE + ";", false);
            m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, POSE, "popPose", "()V", false);
            graphicsArg(m);
            m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, GG, "flush", "()V", false);
        });
        GuiRenderState state = new GuiRenderState();
        GuiGraphics g = graphics(state);
        screen.accept(new Object[] {g});
        List<GuiElementRenderState> drawn = elements(state);
        assertEquals(2, drawn.size());
        ColoredRectangleRenderState first = (ColoredRectangleRenderState) drawn.get(0), second = (ColoredRectangleRenderState) drawn.get(1);
        Vector2f at = first.pose().transformPosition(new Vector2f(1, 2));
        assertEquals(11, at.x, 1e-5);
        assertEquals(22, at.y, 1e-5);
        assertEquals(0x80FF0000, first.col1());
        assertEquals(0xFF80FFFF, second.col1()); // red halved by the old tint
        // popped: the GUI pose is back where it started
        assertTrue(g.pose().equals(new Matrix3x2f(), 1e-6f));
    }

    @Test
    void oldDrawStringAnswersTheEndAndDrawsColoursWithoutAlpha() throws Exception {
        // result[0] = g.drawString(font, "abc", 4, 5, 0x404040, false); g.drawCenteredString(font, "x", 50, 9, 0xFFFFFF)
        Consumer<Object[]> screen = translate("1.20.1", m -> {
            arg(m, 2, "[I");
            m.visitInsn(Opcodes.ICONST_0);
            graphicsArg(m);
            arg(m, 1, FONT);
            m.visitLdcInsn("abc");
            ints(m, 4, 5, 0x404040);
            m.visitInsn(Opcodes.ICONST_0);
            m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, GG, "drawString", "(L" + FONT + ";Ljava/lang/String;IIIZ)I", false);
            m.visitInsn(Opcodes.IASTORE);
            graphicsArg(m);
            arg(m, 1, FONT);
            m.visitLdcInsn("x");
            ints(m, 50, 9, 0xFFFFFF);
            m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, GG, "drawCenteredString", "(L" + FONT + ";Ljava/lang/String;III)V", false);
        });
        Texts state = new Texts();
        int[] result = new int[1];
        screen.accept(new Object[] {graphics(state), font(), result});
        assertEquals(4 + 18, result[0]);
        List<GuiTextRenderState> texts = state.texts;
        assertEquals(2, texts.size());
        assertEquals(0xFF404040, texts.get(0).color);
        assertEquals(0xFFFFFFFF, texts.get(1).color);
        assertEquals(50 - 3, texts.get(1).x);
    }

    @Test
    void theSameTextCallFromA1216ModKeepsItsMeaning() throws Exception {
        Consumer<Object[]> screen = translate("1.21.8", m -> {
            graphicsArg(m);
            arg(m, 1, FONT);
            m.visitLdcInsn("x");
            ints(m, 50, 9, 0xFFFFFF);
            m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, GG, "drawCenteredString", "(L" + FONT + ";Ljava/lang/String;III)V", false);
        });
        Texts state = new Texts();
        screen.accept(new Object[] {graphics(state), font()});
        List<GuiTextRenderState> texts = state.texts;
        assertEquals(0, texts.size()); // alpha 0 means invisible since 1.21.6, as the mod knew
    }

    @Test
    void rotationsAreProjectedOntoTheScreen() throws Exception {
        GuiGraphics g = graphics(new GuiRenderState());
        PoseStack pose = GuiDraw.pose(g);
        pose.pushPose();
        pose.mulPose(new Quaternionf().rotationZ((float) Math.PI / 2));
        Vector2f v = g.pose().transformPosition(new Vector2f(1, 0));
        assertEquals(0, v.x, 1e-5);
        assertEquals(1, v.y, 1e-5);
        pose.scale(2, 3, 4);
        v = g.pose().transformPosition(new Vector2f(1, 1));
        assertEquals(-3, v.x, 1e-5);
        assertEquals(2, v.y, 1e-5);
        pose.popPose();
        assertTrue(g.pose().equals(new Matrix3x2f(), 1e-6f));
        assertTrue(GuiDraw.pose(g) == pose, "one PoseStack per GuiGraphics");
    }

    @Test
    void hooksThatUniversalCraftAddsAreKnownOnlyOnTheirOwner() {
        Rules r = Rules.of("adapt a/Screen.renderBg(I)V universalcraft$renderBg(I)V up=$0 down=$0",
                "adapt a/Screen.other(I)V renamed(I)V up=$0 down=$0");
        assertTrue(r.hook("a/Screen", "universalcraft$renderBg(I)V"));
        assertTrue(!r.hook("a/Other", "universalcraft$renderBg(I)V"), "only the rule's owner gets it");
        assertTrue(!r.hook("a/Screen", "universalcraft$renderBg(J)V"), "same descriptor only");
        assertTrue(!r.hook("a/Screen", "renamed(I)V"), "ordinary new names must exist in the game");
    }
}
