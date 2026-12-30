package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Vector3f;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/**
 * The model block renderer's methods of before 1.21.2 that took a baked model, for old models (rules in
 * models26.rules). 26.4 draws block models into chunk sections and item states only; these draw an old model's quads
 * straight into a vertex consumer, as the old methods did.
 */
public final class ModelsRender {
    private ModelsRender() {}

    private static final Direction[] SIDES = {Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, null};

    /** Custom VertexConsumer wrappers (such as Catnip's UniversalMeshEmitter) that only implement putBulkData. */
    private static final ClassValue<Method> PUT_BULK_ALPHA = new ClassValue<>() {
        @Override
        protected Method computeValue(Class<?> type) {
            return findPutBulk(type, PoseStack.Pose.class, ModelsBakedQuad.class,
                    float.class, float.class, float.class, float.class, int.class, int.class);
        }
    };

    private static final ClassValue<Method> PUT_BULK_ALPHA_FLAG = new ClassValue<>() {
        @Override
        protected Method computeValue(Class<?> type) {
            return findPutBulk(type, PoseStack.Pose.class, ModelsBakedQuad.class,
                    float.class, float.class, float.class, float.class, int.class, int.class, boolean.class);
        }
    };

    private static final ClassValue<Method> PUT_BULK_SHADED_ALPHA = new ClassValue<>() {
        @Override
        protected Method computeValue(Class<?> type) {
            return findPutBulk(type, PoseStack.Pose.class, ModelsBakedQuad.class,
                    float[].class, float.class, float.class, float.class, float.class, int[].class, int.class, boolean.class);
        }
    };

    private static Method findPutBulk(Class<?> type, Class<?>... params) {
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                Method m = c.getDeclaredMethod("putBulkData", params);
                if (!Modifier.isStatic(m.getModifiers()) && !Modifier.isAbstract(m.getModifiers())) {
                    m.setAccessible(true);
                    return m;
                }
            } catch (NoSuchMethodException ignored) { }
        }
        return null;
    }

    private static boolean invokePutBulk(Method m, VertexConsumer buffer, Object... args) {
        if (m == null) return false;
        try {
            m.invoke(buffer, args);
            return true;
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("putBulkData inaccessible on " + buffer.getClass().getName(), e);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException r) throw r;
            if (cause instanceof Error err) throw err;
            throw new IllegalStateException("putBulkData failed on " + buffer.getClass().getName(), cause);
        }
    }

    /** renderModel: every quad, tinted quads in the colour given, at the light given. */
    public static void renderModel(ModelBlockRenderer self, PoseStack.Pose pose, VertexConsumer buffer, BlockState state, ModelsBakedModel model,
                                   float r, float g, float b, int light, int overlay) {
        RandomSource random = RandomSource.create();
        for (Direction side : SIDES) {
            random.setSeed(42L);
            for (ModelsBakedQuad q : model.getQuads(state, side, random, ModelData.EMPTY, null)) {
                boolean tint = q.isTinted();
                put(pose, buffer, q, tint ? Math.clamp(r, 0.0F, 1.0F) : 1, tint ? Math.clamp(g, 0.0F, 1.0F) : 1, tint ? Math.clamp(b, 0.0F, 1.0F) : 1, light, overlay);
            }
        }
    }

    /**
     * Forge's tesselateBlock with model data and a render type: the quads of that type, sides hidden by neighbours left
     * out if asked, at the light of the block's position. The game's smooth lighting and per-face shade are not
     * applied; tinted quads take the block's colour from the level.
     */
    public static void tesselateBlock(ModelBlockRenderer self, net.minecraft.world.level.BlockAndLightGetter level, ModelsBakedModel model, BlockState state, BlockPos pos,
                                      PoseStack poseStack, VertexConsumer buffer, boolean checkSides, RandomSource random, long seed, int overlay,
                                      ModelData data, RenderType renderType) {
        int light = level.getBrightness(LightLayer.SKY, pos) << 20 | level.getBrightness(LightLayer.BLOCK, pos) << 4;
        BlockPos.MutableBlockPos next = new BlockPos.MutableBlockPos();
        for (Direction side : SIDES) {
            if (side != null && checkSides && !Block.shouldRenderFace(state, level.getBlockState(next.setWithOffset(pos, side)), side)) continue;
            random.setSeed(seed);
            for (ModelsBakedQuad q : model.getQuads(state, side, random, data, renderType)) {
                put(poseStack.last(), buffer, q, 1, 1, 1, light, overlay);
            }
        }
    }

    public static void putBulkData(VertexConsumer buffer, PoseStack.Pose pose, ModelsBakedQuad q,
                                   float r, float g, float b, int light, int overlay) {
        putBulkDataAlpha(buffer, pose, q, r, g, b, 1.0F, light, overlay);
    }

    public static void putBulkDataAlpha(VertexConsumer buffer, PoseStack.Pose pose, ModelsBakedQuad q,
                                        float r, float g, float b, float a, int light, int overlay) {
        if (invokePutBulk(PUT_BULK_ALPHA.get(buffer.getClass()), buffer, pose, q, r, g, b, a, light, overlay)) return;
        putVertices(pose, buffer, q, null, r, g, b, a, null, light, overlay, true);
    }

    public static void putBulkDataAlphaFlag(VertexConsumer buffer, PoseStack.Pose pose, ModelsBakedQuad q,
                                            float r, float g, float b, float a, int light, int overlay, boolean readExisting) {
        if (invokePutBulk(PUT_BULK_ALPHA_FLAG.get(buffer.getClass()), buffer, pose, q, r, g, b, a, light, overlay, readExisting)) return;
        putVertices(pose, buffer, q, null, r, g, b, a, null, light, overlay, readExisting);
    }

    public static void putBulkDataShaded(VertexConsumer buffer, PoseStack.Pose pose, ModelsBakedQuad q,
                                         float[] brightness, float r, float g, float b, int[] lights, int overlay, boolean readExisting) {
        putBulkDataShadedAlpha(buffer, pose, q, brightness, r, g, b, 1.0F, lights, overlay, readExisting);
    }

    public static void putBulkDataShadedAlpha(VertexConsumer buffer, PoseStack.Pose pose, ModelsBakedQuad q,
                                              float[] brightness, float r, float g, float b, float a, int[] lights, int overlay, boolean readExisting) {
        if (invokePutBulk(PUT_BULK_SHADED_ALPHA.get(buffer.getClass()), buffer, pose, q, brightness, r, g, b, a, lights, overlay, readExisting)) return;
        putVertices(pose, buffer, q, brightness, r, g, b, a, lights, 0, overlay, readExisting);
    }

    private static void put(PoseStack.Pose pose, VertexConsumer buffer, ModelsBakedQuad q, float r, float g, float b, int light, int overlay) {
        if (invokePutBulk(PUT_BULK_ALPHA.get(buffer.getClass()), buffer, pose, q, r, g, b, 1.0F, light, overlay)) return;
        if (invokePutBulk(PUT_BULK_ALPHA_FLAG.get(buffer.getClass()), buffer, pose, q, r, g, b, 1.0F, light, overlay, true)) return;
        putVertices(pose, buffer, q, null, r, g, b, 1.0F, null, light, overlay, true);
    }

    private static void putVertices(PoseStack.Pose pose, VertexConsumer buffer, ModelsBakedQuad q,
                                    float[] brightness, float r, float g, float b, float a,
                                    int[] lights, int uniformLight, int overlay, boolean readExisting) {
        int[] v = q.getVertices();
        Vector3f face = new Vector3f(q.getDirection().getUnitVec3f());
        for (int i = 0; i < 4; i++) {
            float br = brightness != null ? brightness[i] : 1.0F;
            int argb = readExisting ? ModelsVertices.argb(v, i) : -1;
            int red = Math.clamp((int) (((argb >> 16) & 0xFF) * r * br), 0, 255);
            int green = Math.clamp((int) (((argb >> 8) & 0xFF) * g * br), 0, 255);
            int blue = Math.clamp((int) ((argb & 0xFF) * b * br), 0, 255);
            int alpha = Math.clamp((int) (((argb >>> 24) & 0xFF) * a), 0, 255);
            int own = ModelsVertices.light(v, i);
            int light = lights != null ? lights[i] : uniformLight;
            int packed = Math.max(light & 0xFFFF, own & 0xFFFF) | Math.max(light >>> 16, own >>> 16) << 16;
            Vector3f n = ModelsVertices.hasNormal(v, i)
                    ? new Vector3f(ModelsVertices.normal(v, i, 0), ModelsVertices.normal(v, i, 1), ModelsVertices.normal(v, i, 2)) : face;
            buffer.addVertex(pose, ModelsVertices.x(v, i), ModelsVertices.y(v, i), ModelsVertices.z(v, i))
                    .setColor(red, green, blue, alpha)
                    .setUv(ModelsVertices.u(v, i), ModelsVertices.v(v, i))
                    .setOverlay(overlay)
                    .setLight(packed)
                    .setNormal(pose, n.x(), n.y(), n.z());
        }
    }
}
