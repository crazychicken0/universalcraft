package net.minecraftforge.client.model.pipeline;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Transformation;
import dev.universalcraft.models.ModelsVertexEnd;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** Forge's vertex consumer that moves positions and turns normals by a transformation before passing them on. */
public class TransformingVertexPipeline implements VertexConsumer, ModelsVertexEnd {
    private final VertexConsumer parent;
    private final Matrix4f matrix;
    private final Matrix3f normalMatrix;

    public TransformingVertexPipeline(VertexConsumer parent, Transformation transformation) {
        this.parent = parent;
        matrix = transformation.getMatrixCopy();
        normalMatrix = new Matrix3f(matrix).invert().transpose();
    }

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        Vector4f v = matrix.transform(new Vector4f(x, y, z, 1.0F));
        v.div(v.w);
        parent.addVertex(v.x(), v.y(), v.z());
        return this;
    }

    @Override
    public VertexConsumer setColor(int r, int g, int b, int a) {
        parent.setColor(r, g, b, a);
        return this;
    }

    @Override
    public VertexConsumer setColor(int argb) {
        parent.setColor(argb);
        return this;
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        parent.setUv(u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        parent.setUv1(u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv2(int u, int v) {
        parent.setUv2(u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv3(float u, float v) {
        parent.setUv3(u, v);
        return this;
    }

    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        Vector3f n = normalMatrix.transform(new Vector3f(x, y, z));
        if (n.lengthSquared() > 0) n.normalize();
        parent.setNormal(n.x(), n.y(), n.z());
        return this;
    }

    @Override
    public VertexConsumer setLineWidth(float width) {
        parent.setLineWidth(width);
        return this;
    }

    @Override
    public void universalcraft$endVertex() {
        if (parent instanceof ModelsVertexEnd e) e.universalcraft$endVertex();
    }
}
