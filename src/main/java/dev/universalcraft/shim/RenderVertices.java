package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.util.ARGB;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * VertexConsumer and PoseStack as mods made before 1.21 call them (rules in render.rules). 1.21 renamed the vertex
 * setters, took positions as floats and ended each vertex when the next one starts; PoseStack took read-only joml types.
 */
public final class RenderVertices {
    private RenderVertices() {}

    /** vertex(double, double, double): positions are floats since 1.21, as the buffers always stored them. */
    public static VertexConsumer vertex(VertexConsumer c, double x, double y, double z) {
        return c.addVertex((float) x, (float) y, (float) z);
    }

    /**
     * endVertex(): since 1.21 a vertex is complete once its elements are set, and the next addVertex (or building
     * the buffer) closes it. Old code called this after setting every element of the vertex, so nothing is left to do.
     */
    public static void endVertex(VertexConsumer c) {
    }

    /** uv2(int): the packed light, now setLight. */
    public static VertexConsumer light(VertexConsumer c, int packed) {
        return c.setLight(packed);
    }

    /** overlayCoords(int, int), now setUv1. */
    public static VertexConsumer overlayCoords(VertexConsumer c, int u, int v) {
        return c.setUv1(u, v);
    }

    /** normal(Matrix3f, x, y, z), as 1.20.1 did it: the normal is transformed, then set. */
    public static VertexConsumer normal(VertexConsumer c, Matrix3f m, float x, float y, float z) {
        Vector3f v = m.transform(new Vector3f(x, y, z));
        return c.setNormal(v.x(), v.y(), v.z());
    }

    /** vertex(x, y, z, r, g, b, a, u, v, overlay, light, nx, ny, nz): the colour is now one packed int. */
    public static void vertexFull(VertexConsumer c, float x, float y, float z, float r, float g, float b, float a, float u, float v,
                                  int overlay, int light, float nx, float ny, float nz) {
        c.addVertex(x, y, z, ARGB.colorFromFloat(a, r, g, b), u, v, overlay, light, nx, ny, nz);
    }

    /** putBulkData(pose, quad, r, g, b, light, overlay): the alpha added in 1.21 was 1 before. */
    public static void putBulkData(VertexConsumer c, PoseStack.Pose pose, BakedQuad quad, float r, float g, float b, int light, int overlay) {
        c.putBulkData(pose, quad, r, g, b, 1.0F, light, overlay);
    }

    /** putBulkData(pose, quad, brightness, r, g, b, lights, overlay, readExisting): the same. */
    public static void putBulkDataShaded(VertexConsumer c, PoseStack.Pose pose, BakedQuad quad, float[] brightness, float r, float g, float b,
                                         int[] lights, int overlay, boolean readExisting) {
        c.putBulkData(pose, quad, brightness, r, g, b, 1.0F, lights, overlay, readExisting);
    }

    /** PoseStack.mulPose(Quaternionf): now takes Quaternionfc. */
    public static void mulPose(PoseStack s, Quaternionf q) {
        s.mulPose(q);
    }

    /** PoseStack.rotateAround(Quaternionf, x, y, z). */
    public static void rotateAround(PoseStack s, Quaternionf q, float x, float y, float z) {
        s.rotateAround(q, x, y, z);
    }

    /** PoseStack.mulPoseMatrix(Matrix4f), now mulPose(Matrix4fc). */
    public static void mulPoseMatrix(PoseStack s, Matrix4f m) {
        s.mulPose(m);
    }

    /** PoseStack.clear(): it answered whether only the first pose was left, which isEmpty answers now. */
    public static boolean clear(PoseStack s) {
        return s.isEmpty();
    }
}
