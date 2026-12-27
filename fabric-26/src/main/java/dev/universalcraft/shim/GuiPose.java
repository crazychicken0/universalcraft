package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionfc;

/** GuiPose for 26.4: the same PoseStack facade over the extractor's 2D pose; PoseStack.mulPose(rotation) is rotate. */
public final class GuiPose extends PoseStack {
    private static final Map<GuiGraphicsExtractor, GuiPose> POSES = new WeakHashMap<>();
    private final Matrix3x2fStack flat;

    private GuiPose(Matrix3x2fStack flat) { this.flat = flat; }

    public static PoseStack of(GuiGraphicsExtractor g) {
        return POSES.computeIfAbsent(g, k -> new GuiPose(k.pose()));
    }

    @Override public void pushPose() { super.pushPose(); flat.pushMatrix(); }
    @Override public void popPose() { super.popPose(); flat.popMatrix(); }
    @Override public void translate(float x, float y, float z) { super.translate(x, y, z); flat.translate(x, y); }
    @Override public void translate(double x, double y, double z) { translate((float) x, (float) y, (float) z); }
    @Override public void translate(Vec3 v) { translate((float) v.x, (float) v.y, (float) v.z); }
    @Override public void scale(float x, float y, float z) { super.scale(x, y, z); flat.scale(x, y); }
    @Override public void setIdentity() { super.setIdentity(); flat.identity(); }

    @Override public void rotate(Quaternionfc q) {
        super.rotate(q);
        flat.mul(project(new Matrix4f().rotation(q)));
    }

    @Override public void rotate(Axis axis, float radians) { rotate(axis.rotation(radians)); }
    @Override public void rotateDegrees(Axis axis, float degrees) { rotate(axis.rotationDegrees(degrees)); }

    @Override public void mulPose(Matrix4fc m) {
        super.mulPose(m);
        flat.mul(project(m));
    }

    @Override public void rotateAround(Quaternionfc q, float x, float y, float z) {
        translate(x, y, z);
        rotate(q);
        translate(-x, -y, -z);
    }

    static Matrix3x2f project(Matrix4fc m) {
        return new Matrix3x2f(m.m00(), m.m01(), m.m10(), m.m11(), m.m30(), m.m31());
    }
}
