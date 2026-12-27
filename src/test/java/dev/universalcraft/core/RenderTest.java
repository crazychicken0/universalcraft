package dev.universalcraft.core;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.universalcraft.shim.RenderCapture;
import dev.universalcraft.shim.RenderOldBlockEntity;
import dev.universalcraft.shim.RenderVertices;
import net.minecraft.SharedConstants;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Old renderers drawing through the shims, against the real game classes. */
class RenderTest {
    @BeforeAll
    static void startGame() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    /** What a vertex consumer was told, one string per call. */
    static final class Log implements VertexConsumer {
        final List<String> calls = new ArrayList<>();

        public VertexConsumer addVertex(float x, float y, float z) { calls.add("pos " + x + " " + y + " " + z); return this; }
        public VertexConsumer setColor(int r, int g, int b, int a) { calls.add("color " + r + " " + g + " " + b + " " + a); return this; }
        public VertexConsumer setUv(float u, float v) { calls.add("uv " + u + " " + v); return this; }
        public VertexConsumer setUv1(int u, int v) { calls.add("uv1 " + u + " " + v); return this; }
        public VertexConsumer setUv2(int u, int v) { calls.add("uv2 " + u + " " + v); return this; }
        public VertexConsumer setNormal(float x, float y, float z) { calls.add("normal " + x + " " + y + " " + z); return this; }
    }

    /** A render type object; the capture only uses it as a key, so its pipeline is never built here. */
    private static RenderType someType() throws Exception {
        var unsafe = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe");
        unsafe.setAccessible(true);
        Object u = unsafe.get(null);
        // RenderType first, as the game does: starting with the subclass would run RenderType's set-up half-way into its own.
        Class.forName("net.minecraft.client.renderer.RenderType");
        Class<?> concrete = Class.forName("net.minecraft.client.renderer.RenderType$CompositeRenderType");
        return (RenderType) u.getClass().getMethod("allocateInstance", Class.class).invoke(u, concrete);
    }

    /** A collector that runs each custom geometry at once into the given consumer, and records the types. */
    private static SubmitNodeCollector collector(VertexConsumer into, List<RenderType> types) {
        return (SubmitNodeCollector) Proxy.newProxyInstance(RenderTest.class.getClassLoader(), new Class<?>[] {SubmitNodeCollector.class}, (p, m, a) -> {
            if (m.getName().equals("submitCustomGeometry")) {
                types.add((RenderType) a[1]);
                ((SubmitNodeCollector.CustomGeometryRenderer) a[2]).render(((PoseStack) a[0]).last(), into);
                return null;
            }
            throw new UnsupportedOperationException(m.getName());
        });
    }

    /** Draws one vertex the way 1.20.1 code did: vertex, color, uv, overlay, light, normal, endVertex. */
    private static void oldQuadVertex(VertexConsumer c, PoseStack pose) {
        VertexConsumer v = RenderVertices.vertex(c.addVertex(pose.last().pose(), 1, 2, 3), 0, 0, 0); // a second vertex at the origin
        v.setColor(10, 20, 30, 40).setUv(0.25F, 0.5F);
        RenderVertices.overlayCoords(v, 0, 10);
        RenderVertices.light(v, 0x00F000F0);
        RenderVertices.normal(v, new Matrix3f(), 0, 1, 0);
        RenderVertices.endVertex(v);
    }

    @Test
    void recordedVerticesReachTheBufferUnchanged() throws Exception {
        Log out = new Log();
        List<RenderType> types = new ArrayList<>();
        RenderType type = someType();
        RenderCapture capture = new RenderCapture(collector(out, types));
        PoseStack pose = new PoseStack();
        pose.translate(10, 0, 0);
        RenderVertices.mulPose(pose, new Quaternionf());
        oldQuadVertex(capture.getBuffer(type), pose);
        assertTrue(out.calls.isEmpty(), "nothing is drawn before submit");
        capture.submit();
        assertEquals(List.of(type), types);
        assertEquals(List.of("pos 11.0 2.0 3.0", "pos 0.0 0.0 0.0", "color 10 20 30 40", "uv 0.25 0.5", "uv1 0 10", "uv2 240 240",
                "normal 0.0 1.0 0.0"), out.calls);
    }

    /** A block entity renderer as a 1.20.1 mod wrote it (its render method is method_3569 in that mod). */
    static final class OldChestRenderer implements RenderOldBlockEntity<BlockEntity> {
        final RenderType type;
        BlockEntity seen;
        float tick;
        int light, overlay;

        OldChestRenderer(RenderType type) { this.type = type; }

        @Override
        public void method_3569(BlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {
            seen = be;
            tick = partialTick;
            this.light = light;
            this.overlay = overlay;
            buffers.getBuffer(type).addVertex(poseStack.last().pose(), 0, 1, 0).setColor(-1);
        }
    }

    @Test
    void anOldBlockEntityRendererDrawsWhenSubmitted() throws Exception {
        RenderType type = someType();
        OldChestRenderer renderer = new OldChestRenderer(type);
        ChestBlockEntity chest = new ChestBlockEntity(new BlockPos(1, 2, 3), Blocks.CHEST.defaultBlockState());
        RenderOldBlockEntity.State state = renderer.createRenderState();
        renderer.extractRenderState(chest, state, 0.5F, net.minecraft.world.phys.Vec3.ZERO, null);
        state.lightCoords = 0x00A000B0;
        Log out = new Log();
        List<RenderType> types = new ArrayList<>();
        PoseStack pose = new PoseStack();
        pose.translate(1, 2, 3);
        renderer.submit(state, pose, collector(out, types), null);
        assertSame(chest, renderer.seen);
        assertEquals(0.5F, renderer.tick);
        assertEquals(0x00A000B0, renderer.light);
        assertEquals(OverlayTexture.NO_OVERLAY, renderer.overlay);
        assertEquals(List.of(type), types);
        assertEquals(List.of("pos 1.0 3.0 3.0", "color 255 255 255 255"), out.calls);
        assertTrue(renderer.shouldRenderOffScreen());
    }
}
