package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * What a fishing line renderer of before 26.1 used, on 26.4 (rules in client26-26.rules).
 *
 * <p>The old line was a line strip: RenderType.lineStrip(), then one FishingHookRenderer.stringVertex per point. 26.4
 * has no line strip render type, only lines, where every two vertices make a segment, as its own fishing line draws.
 * So {@link #lineStrip} begins a strip and answers the lines type, and {@link #stringVertex} draws, from the second
 * point of the strip on, the segment from the point before, the way 26.4's renderer draws it. Vertices a mod adds to the
 * strip's buffer by other means than stringVertex are not joined.
 */
public final class ClientFishing26 {
    private ClientFishing26() {}

    /** The fraction of the point before in the strip being drawn, NaN at its start. */
    private static final ThreadLocal<float[]> LAST = ThreadLocal.withInitial(() -> new float[] {Float.NaN});

    /** RenderType.lineStrip() */
    public static RenderType lineStrip() {
        LAST.get()[0] = Float.NaN;
        return RenderTypes.lines();
    }

    /** FishingHookRenderer.stringVertex(x, y, z, consumer, pose, t, next): one point of the strip, at t. */
    public static void stringVertex(float x, float y, float z, VertexConsumer consumer, PoseStack.Pose pose, float t, float next) {
        float[] last = LAST.get();
        float before = last[0];
        last[0] = t;
        if (Float.isNaN(before)) return;
        float width = Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
        vertex(x, y, z, consumer, pose, before, t, width);
        vertex(x, y, z, consumer, pose, t, before, width);
    }

    /** 26.4's FishingHookRenderer.stringVertex, which is private. */
    private static void vertex(float x, float y, float z, VertexConsumer consumer, PoseStack.Pose pose, float t, float to, float width) {
        Vector3f here = sag(x, y, z, t), along = sag(x, y, z, to).sub(here).normalize();
        consumer.addVertex(pose, here.x, here.y, here.z).setColor(0xFF000000).setNormal(pose, along.x, along.y, along.z).setLineWidth(width);
    }

    /** The point of the hanging line at fraction t of the way to (x, y, z): straight sideways, sagging in height. */
    private static Vector3f sag(float x, float y, float z, float t) {
        return new Vector3f(x * t, y * (t * t + t) * 0.5F + 0.25F, z * t);
    }

    /** RenderType.entityCutout(texture): the culling cutout type, which 26.4 calls entityCutoutCull. */
    public static RenderType entityCutout(Identifier texture) {
        return RenderTypes.entityCutoutCull(texture);
    }

    /** EntityRenderDispatcher.cameraOrientation(): the camera's rotation, which the dispatcher used to copy. */
    public static Quaternionf cameraOrientation(EntityRenderDispatcher dispatcher) {
        return dispatcher.camera.rotation();
    }

    /** Camera.getNearPlane(): the near plane at the field of view option, as before 26.1. */
    public static Camera.NearPlane getNearPlane(Camera camera) {
        return camera.getNearPlane(Minecraft.getInstance().options.fov().get());
    }

    /** LivingEntity.getAttackAnim(partialTick): the swing's progress, now kept in the swing state. */
    public static float getAttackAnim(LivingEntity player, float partialTick) {
        return player.getSwingAnimation(partialTick);
    }
}
