package dev.universalcraft.core;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.universalcraft.shim.RenderOldEntity;
import net.minecraft.SharedConstants;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Entity renderers written before 1.21.2, through the "extend" rule and RenderOldEntity. */
class RenderEntityTest {
    @BeforeAll
    static void startGame() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static final String OLD = "net/minecraft/class_897", SHIM = "dev/universalcraft/shim/RenderOldEntity";

    /** A mod class extending OLD: its constructor calls super, render calls super.render, make builds a fresh OLD. */
    private static byte[] modRenderer() {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/Renderer", "L" + OLD + "<Lmod/Thing;>;", OLD, null);
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "(Ljava/lang/Object;)V", null, null);
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitVarInsn(Opcodes.ALOAD, 1);
        m.visitMethodInsn(Opcodes.INVOKESPECIAL, OLD, "<init>", "(Ljava/lang/Object;)V", false);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(2, 2);
        m.visitEnd();
        m = w.visitMethod(Opcodes.ACC_PUBLIC, "render", "()V", null, null);
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitMethodInsn(Opcodes.INVOKESPECIAL, OLD, "method_3936", "()V", false);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(1, 1);
        m.visitEnd();
        m = w.visitMethod(Opcodes.ACC_PUBLIC, "make", "()Ljava/lang/Object;", null, null);
        m.visitTypeInsn(Opcodes.NEW, OLD);
        m.visitInsn(Opcodes.DUP);
        m.visitInsn(Opcodes.ACONST_NULL);
        m.visitMethodInsn(Opcodes.INVOKESPECIAL, OLD, "<init>", "(Ljava/lang/Object;)V", false);
        m.visitInsn(Opcodes.ARETURN);
        m.visitMaxs(3, 1);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    private static MethodInsnNode call(ClassNode n, String method) {
        for (MethodNode m : n.methods) {
            if (!m.name.equals(method)) continue;
            for (var i : m.instructions) if (i instanceof MethodInsnNode c) return c;
        }
        throw new AssertionError(method);
    }

    @Test
    void extendRuleSwapsTheSuperclassAndItsSuperCalls() {
        Rules rules = Rules.of("extend " + OLD + " " + SHIM);
        ClassNode n = new ClassNode();
        new ClassReader(rules.classes(modRenderer(), Map.of())).accept(n, 0);
        assertEquals(SHIM, n.superName);
        assertEquals("L" + SHIM + "<Lmod/Thing;>;", n.signature);
        assertEquals(SHIM, call(n, "<init>").owner, "the super constructor call");
        assertEquals(SHIM, call(n, "render").owner, "a super call");
        assertEquals(OLD, call(n, "make").owner, "a new instance of the old class is left alone");
        assertTrue(rules.used.contains("extend " + OLD));
    }

    @Test
    void anExtendRuleForNewerModsLeavesOldOnesAlone() {
        Rules rules = Rules.of("<1.21.2 extend " + OLD + " " + SHIM);
        rules.source("1.21.4");
        ClassNode n = new ClassNode();
        new ClassReader(rules.classes(modRenderer(), Map.of())).accept(n, 0);
        assertEquals(OLD, n.superName);
        rules.source("1.20.1");
        n = new ClassNode();
        new ClassReader(rules.classes(modRenderer(), Map.of())).accept(n, 0);
        assertEquals(SHIM, n.superName);
    }

    /** A 1.20.1 renderer as a mod wrote it, after translation (its methods are method_3936 and so on). */
    static final class OldArrowRenderer extends RenderOldEntity<Entity> {
        Entity seen;
        float yaw, tick;
        int light;
        MultiBufferSource buffers;
        boolean callSuper, showName;

        OldArrowRenderer() {
            super(context());
        }

        @Override
        public void method_3936(Entity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
            seen = entity;
            this.yaw = yaw;
            tick = partialTick;
            this.light = light;
            this.buffers = buffers;
            if (callSuper) super.method_3936(entity, yaw, partialTick, poseStack, buffers, light);
        }

        @Override
        public ResourceLocation method_3931(Entity entity) {
            return ResourceLocation.withDefaultNamespace("textures/entity/arrow.png");
        }

        @Override
        protected boolean method_3921(Entity entity) {
            return showName;
        }

        @Override
        public Vec3 method_23169(Entity entity, float partialTick) {
            return new Vec3(0, partialTick, 0);
        }

        /** What the game asks now, at some distance. */
        boolean shouldShowNameForTest(Entity entity) {
            return shouldShowName(entity, 100.0);
        }
    }

    /** A context without a game behind it: the renderer only keeps its dispatcher and font, both absent here. */
    private static EntityRendererProvider.Context context() {
        try {
            return allocate(EntityRendererProvider.Context.class);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static <T> T allocate(Class<T> type) throws Exception {
        var unsafe = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe");
        unsafe.setAccessible(true);
        Object u = unsafe.get(null);
        return type.cast(u.getClass().getMethod("allocateInstance", Class.class).invoke(u, type));
    }

    /** A collector that refuses everything: the old renderer drew nothing and the state has no name tag or leash. */
    private static SubmitNodeCollector refusing(List<String> asked) {
        return (SubmitNodeCollector) Proxy.newProxyInstance(RenderEntityTest.class.getClassLoader(), new Class<?>[] {SubmitNodeCollector.class}, (p, m, a) -> {
            asked.add(m.getName());
            return null;
        });
    }

    @Test
    void anOldEntityRendererIsCalledWithWhatTheOldDispatcherGave() throws Exception {
        OldArrowRenderer renderer = new OldArrowRenderer();
        Entity stand = allocate(ArmorStand.class);
        RenderOldEntity.State state = renderer.createRenderState();
        state.entity = stand;
        state.partialTick = 0.25F;
        state.yaw = 90F;
        state.lightCoords = 0x00F000F0;
        List<String> asked = new ArrayList<>();
        renderer.callSuper = true;
        renderer.submit(state, new PoseStack(), refusing(asked), null);
        assertSame(stand, renderer.seen);
        assertEquals(90F, renderer.yaw);
        assertEquals(0.25F, renderer.tick);
        assertEquals(0x00F000F0, renderer.light);
        assertTrue(renderer.buffers instanceof dev.universalcraft.shim.RenderCapture);
        assertTrue(asked.isEmpty(), "nothing drawn, no name tag: " + asked);
        assertEquals(new Vec3(0, 0.25, 0), renderer.getRenderOffset(state), "the old render offset");
    }

    @Test
    void theOldNameTagDecisionAndASuperRenderOutsideSubmit() throws Exception {
        OldArrowRenderer renderer = new OldArrowRenderer();
        Entity stand = allocate(ArmorStand.class);
        renderer.showName = true;
        assertTrue(renderer.shouldShowNameForTest(stand));
        renderer.showName = false;
        assertFalse(renderer.shouldShowNameForTest(stand));
        // A super.render() outside the renderer's own submit has no state to draw a name tag from, and draws nothing.
        renderer.callSuper = true;
        renderer.method_3936(stand, 0, 0, new PoseStack(), type -> { throw new AssertionError(); }, 0);
        assertSame(stand, renderer.seen);
        assertNull(renderer.createRenderState().entity);
    }
}
