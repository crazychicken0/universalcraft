package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;

/**
 * The BufferBuilder that Tesselator.getBuilder() hands old mods in a GUI (see GuiImmediate). Old code keeps the builder
 * in a variable typed BufferBuilder and calls begin, the vertex setters and end on it, so it has to be one; every
 * vertex setter is answered here, into a {@link GuiImmediateMesh}, and the game's buffer behind it is never used
 * (it has none: nothing here reaches the superclass's memory).
 */
public final class GuiImmediateBuilder extends BufferBuilder {
    final GuiImmediateMesh mesh = new GuiImmediateMesh();

    GuiImmediateBuilder() { super(null, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION); }

    @Override public VertexConsumer addVertex(float x, float y, float z) { mesh.addVertex(x, y, z); return this; }
    @Override public VertexConsumer setColor(int r, int g, int b, int a) { mesh.rgba(r, g, b, a); return this; }
    @Override public VertexConsumer setColor(int argb) { mesh.argb(argb); return this; }
    @Override public VertexConsumer setUv(float u, float v) { mesh.uv(u, v); return this; }
    // overlay, light and normals have no meaning for the GUI pipelines the old GUI shaders map to
    @Override public VertexConsumer setUv1(int u, int v) { return this; }
    @Override public VertexConsumer setOverlay(int overlay) { return this; }
    @Override public VertexConsumer setUv2(int u, int v) { return this; }
    @Override public VertexConsumer setLight(int light) { return this; }
    @Override public VertexConsumer setNormal(float x, float y, float z) { return this; }

    @Override
    public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float nx, float ny, float nz) {
        mesh.addVertex(x, y, z);
        mesh.argb(color);
        mesh.uv(u, v);
    }

    @Override public MeshData build() { throw unsupported(); }
    @Override public MeshData buildOrThrow() { throw unsupported(); }

    private static UnsupportedOperationException unsupported() {
        return new UnsupportedOperationException("UniversalCraft: this BufferBuilder stands in for an old GUI Tesselator; it is drawn by BufferUploader, not built into a mesh");
    }
}
