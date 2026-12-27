package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionfc;

/**
 * What {@code GuiGraphics.pose()} returned before 1.21.6: a PoseStack. Since then GUI drawing is flat and positioned by
 * a {@link Matrix3x2fStack}; this PoseStack passes every change on to that stack, dropping what has no meaning in 2D
 * (the z of translations and scales; rotations are projected onto the screen plane). Its own 3D pose is kept as well,
 * so {@link #last()} still answers. One per GuiGraphics, so pushes and pops from separate calls pair up.
 */
public final class GuiPose extends PoseStack {
    private static final Map<GuiGraphics, GuiPose> POSES = new WeakHashMap<>();
    private final Matrix3x2fStack flat;

    private GuiPose(Matrix3x2fStack flat) { this.flat = flat; }

    /** GuiGraphics.pose() as old mods called it. */
    public static PoseStack of(GuiGraphics g) {
        return POSES.computeIfAbsent(g, k -> new GuiPose(k.pose()));
    }

    @Override public void pushPose() { super.pushPose(); flat.pushMatrix(); }
    @Override public void popPose() { super.popPose(); flat.popMatrix(); }
    @Override public void translate(float x, float y, float z) { super.translate(x, y, z); flat.translate(x, y); }
    @Override public void translate(double x, double y, double z) { translate((float) x, (float) y, (float) z); }
    @Override public void translate(Vec3 v) { translate((float) v.x, (float) v.y, (float) v.z); }
    @Override public void scale(float x, float y, float z) { super.scale(x, y, z); flat.scale(x, y); }
    @Override public void setIdentity() { super.setIdentity(); flat.identity(); }

    @Override public void mulPose(Quaternionfc q) {
        super.mulPose(q);
        flat.mul(project(new Matrix4f().rotation(q)));
    }

    @Override public void mulPose(Matrix4fc m) {
        super.mulPose(m);
        flat.mul(project(m));
    }

    @Override public void rotateAround(Quaternionfc q, float x, float y, float z) {
        translate(x, y, z);
        mulPose(q);
        translate(-x, -y, -z);
    }

    /** The part of a 3D transform that acts on the screen plane (z = 0, seen along z). */
    static Matrix3x2f project(Matrix4fc m) {
        return new Matrix3x2f(m.m00(), m.m01(), m.m10(), m.m11(), m.m30(), m.m31());
    }
}
