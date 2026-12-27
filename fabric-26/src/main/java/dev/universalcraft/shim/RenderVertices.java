package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.util.ARGB;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;

/**
 * The copy for 26.4 (rules in render.rules and render26.rules). Beyond what 1.21 changed (see the 1.21.10 copy), 26.4
 * renamed PoseStack.mulPose(Quaternionfc) to rotate and takes Matrix4fc for positions, and putBulkData became
 * putBakedQuad with a QuadInstance.
 */
public final class RenderVertices {
    private RenderVertices() {}

    public static VertexConsumer vertex(VertexConsumer c, double x, double y, double z) {
        return c.addVertex((float) x, (float) y, (float) z);
    }

    /** See the 1.21.10 copy: a vertex is complete once its elements are set. */
    public static void endVertex(VertexConsumer c) {
        // Forge's quad bakers (dev.universalcraft.models) still need to know where a vertex ends.
        if (c instanceof dev.universalcraft.models.ModelsVertexEnd e) e.universalcraft$endVertex();
    }

    public static VertexConsumer light(VertexConsumer c, int packed) {
        return c.setLight(packed);
    }

    public static VertexConsumer overlayCoords(VertexConsumer c, int u, int v) {
        return c.setUv1(u, v);
    }

    public static VertexConsumer normal(VertexConsumer c, Matrix3f m, float x, float y, float z) {
        Vector3f v = m.transform(new Vector3f(x, y, z));
        return c.setNormal(v.x(), v.y(), v.z());
    }

    public static void vertexFull(VertexConsumer c, float x, float y, float z, float r, float g, float b, float a, float u, float v,
                                  int overlay, int light, float nx, float ny, float nz) {
        c.addVertex(x, y, z, ARGB.colorFromFloat(a, r, g, b), u, v, overlay, light, nx, ny, nz);
    }

    /** putBulkData(pose, quad, r, g, b, light, overlay), before 1.21: alpha 1. */
    public static void putBulkData(VertexConsumer c, PoseStack.Pose pose, BakedQuad quad, float r, float g, float b, int light, int overlay) {
        putBulkDataAlpha(c, pose, quad, r, g, b, 1.0F, light, overlay);
    }

    /**
     * putBulkData(pose, quad, r, g, b, a, light, overlay), 1.21 to 1.21.11: now putBakedQuad, given the colour, light
     * and overlay in a QuadInstance. The old method passed full brightness and the same light for all four corners,
     * which is what a new QuadInstance holds until set.
     */
    public static void putBulkDataAlpha(VertexConsumer c, PoseStack.Pose pose, BakedQuad quad, float r, float g, float b, float a, int light, int overlay) {
        QuadInstance q = new QuadInstance();
        q.setColor(ARGB.colorFromFloat(a, r, g, b));
        q.setLightCoords(light);
        q.setOverlayCoords(overlay);
        c.putBakedQuad(pose, quad, q);
    }

    /** putBulkData(pose, quad, brightness, r, g, b, lights, overlay, readExisting), before 1.21: alpha 1. */
    public static void putBulkDataShaded(VertexConsumer c, PoseStack.Pose pose, BakedQuad quad, float[] brightness, float r, float g, float b,
                                         int[] lights, int overlay, boolean readExisting) {
        putBulkDataShadedAlpha(c, pose, quad, brightness, r, g, b, 1.0F, lights, overlay, readExisting);
    }

    /**
     * putBulkData(pose, quad, brightness, r, g, b, a, lights, overlay, readExisting), 1.21 to 1.21.11: the brightness
     * (0 to 1) and light of each corner go into the QuadInstance, brightness as 0 to 255. readExisting multiplied in the
     * colour stored in each vertex of the quad; quads have stored no colour since 26.1, and before that the game's own
     * quads stored white, so it changes nothing.
     */
    public static void putBulkDataShadedAlpha(VertexConsumer c, PoseStack.Pose pose, BakedQuad quad, float[] brightness, float r, float g, float b,
                                              float a, int[] lights, int overlay, boolean readExisting) {
        QuadInstance q = new QuadInstance();
        q.setColor(ARGB.colorFromFloat(a, r, g, b));
        for (int i = 0; i < 4; i++) {
            q.setBrightness(i, (short) Math.clamp(Math.round(brightness[i] * 255.0F), 0, 255));
            q.setLightCoords(i, lights[i]);
        }
        q.setOverlayCoords(overlay);
        c.putBakedQuad(pose, quad, q);
    }

    /** addVertex(Matrix4f, x, y, z): now takes Matrix4fc. */
    public static VertexConsumer addVertexMatrix(VertexConsumer c, Matrix4f m, float x, float y, float z) {
        return c.addVertex(m, x, y, z);
    }

    public static void mulPose(PoseStack s, Quaternionf q) {
        s.rotate(q);
    }

    /** PoseStack.mulPose(Quaternionfc), as 1.21.2 to 1.21.11 named it; now rotate. */
    public static void mulPoseReadOnly(PoseStack s, Quaternionfc q) {
        s.rotate(q);
    }

    public static void rotateAround(PoseStack s, Quaternionf q, float x, float y, float z) {
        s.rotateAround(q, x, y, z);
    }

    public static void mulPoseMatrix(PoseStack s, Matrix4f m) {
        s.mulPose(m);
    }

    public static boolean clear(PoseStack s) {
        return s.isEmpty();
    }
}
