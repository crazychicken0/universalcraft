package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;

/**
 * NeoForge's QuadBakingVertexConsumer: collects four vertices and makes a quad of them, in the old vertex layout that
 * {@link ModelsBakedQuad} keeps (position, colour, texture coordinates, light, normal).
 */
public class NeoQuadBaker implements VertexConsumer {
    private static final int INTS = 8;

    private int[] data = new int[4 * INTS];
    private int vertex = -1;
    private int tintIndex = -1;
    private Direction direction = Direction.DOWN;
    private TextureAtlasSprite sprite;
    private boolean shade = true;
    private boolean ambientOcclusion = true;

    public void setTintIndex(int tintIndex) {
        this.tintIndex = tintIndex;
    }

    public void setDirection(Direction direction) {
        this.direction = direction;
    }

    public void setSprite(TextureAtlasSprite sprite) {
        this.sprite = sprite;
    }

    public void setShade(boolean shade) {
        this.shade = shade;
    }

    public void setHasAmbientOcclusion(boolean ambientOcclusion) {
        this.ambientOcclusion = ambientOcclusion;
    }

    private void put(int offset, int value) {
        data[(vertex & 3) * INTS + offset] = value;
    }

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        vertex++;
        put(0, Float.floatToRawIntBits(x));
        put(1, Float.floatToRawIntBits(y));
        put(2, Float.floatToRawIntBits(z));
        put(3, -1);
        return this;
    }

    @Override
    public VertexConsumer setColor(int r, int g, int b, int a) {
        put(3, r & 0xFF | (g & 0xFF) << 8 | (b & 0xFF) << 16 | a << 24);
        return this;
    }

    @Override
    public VertexConsumer setColor(int color) {
        return setColor(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, color >>> 24);
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        put(4, Float.floatToRawIntBits(u));
        put(5, Float.floatToRawIntBits(v));
        return this;
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        return this;
    }

    @Override
    public VertexConsumer setUv2(int u, int v) {
        put(6, u & 0xFFFF | v << 16);
        return this;
    }

    @Override
    public VertexConsumer setUv3(float u, float v) {
        return this;
    }

    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        put(7, (byte) (x * 127) & 0xFF | ((byte) (y * 127) & 0xFF) << 8 | ((byte) (z * 127) & 0xFF) << 16);
        return this;
    }

    @Override
    public VertexConsumer setLineWidth(float width) {
        return this;
    }

    public ModelsBakedQuad bakeQuad() {
        if (vertex < 3 || sprite == null) throw new IllegalStateException("a quad needs four vertices and a sprite");
        ModelsBakedQuad quad = new ModelsBakedQuad(data, tintIndex, direction, sprite, shade, ambientOcclusion);
        data = new int[4 * INTS];
        vertex = -1;
        return quad;
    }
}