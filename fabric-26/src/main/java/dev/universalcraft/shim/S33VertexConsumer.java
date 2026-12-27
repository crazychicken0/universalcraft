package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.ARGB;

/**
 * VertexConsumer of before 1.21, for mods' own consumers ("implement" rule in screens33-26.rules), mostly wrappers that
 * change what another consumer is given. The new methods call the old ones the mod overrides. A vertex is complete
 * once its elements are set now, so endVertex has nothing that would call it.
 */
public interface S33VertexConsumer extends VertexConsumer {
    /** vertex(double, double, double), under the name it has after translation. */
    VertexConsumer addVertex(double x, double y, double z);

    VertexConsumer overlayCoords(int u, int v);

    default void endVertex() {
    }

    default void defaultColor(int r, int g, int b, int a) {
        S33Vertices.once("defaultColor");
    }

    default void unsetDefaultColor() {
    }

    @Override
    default VertexConsumer addVertex(float x, float y, float z) {
        addVertex((double) x, (double) y, (double) z);
        return this;
    }

    @Override
    default VertexConsumer setColor(int argb) {
        return setColor(ARGB.red(argb), ARGB.green(argb), ARGB.blue(argb), ARGB.alpha(argb));
    }

    @Override
    default VertexConsumer setUv1(int u, int v) {
        overlayCoords(u, v);
        return this;
    }

    @Override
    default VertexConsumer setUv3(float u, float v) {
        S33Vertices.once("setUv3");
        return this;
    }

    @Override
    default VertexConsumer setLineWidth(float width) {
        S33Vertices.once("setLineWidth");
        return this;
    }
}