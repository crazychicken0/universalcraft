package net.minecraftforge.client.model.pipeline;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.universalcraft.models.ModelsVertexEnd;
import dev.universalcraft.shim.ModelsBakedQuad;
import dev.universalcraft.shim.ModelsVertices;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;

import java.util.function.Consumer;

/**
 * Forge's vertex consumer that bakes what is drawn into it into quads of old vertex data, four vertices each. A quad is
 * done at the end of its fourth vertex: Forge's endVertex, which old mods still call (the call reaches here through
 * {@link ModelsVertexEnd}), or else when a fifth vertex starts.
 */
public class QuadBakingVertexConsumer implements VertexConsumer, ModelsVertexEnd {
    private final Consumer<ModelsBakedQuad> quadConsumer;
    private int vertexIndex = 0;
    private boolean started;
    private int[] quadData = new int[ModelsVertices.STRIDE * 4];
    private Direction direction = Direction.DOWN;
    private TextureAtlasSprite sprite;
    private int tintIndex = -1;
    private boolean shade = true;
    private boolean hasAmbientOcclusion = true;

    public QuadBakingVertexConsumer(Consumer<ModelsBakedQuad> quadConsumer) {
        this.quadConsumer = quadConsumer;
    }

    private int at(int element) {
        return vertexIndex * ModelsVertices.STRIDE + element;
    }

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        if (started) universalcraft$endVertex();
        started = true;
        quadData[at(0)] = Float.floatToRawIntBits(x);
        quadData[at(1)] = Float.floatToRawIntBits(y);
        quadData[at(2)] = Float.floatToRawIntBits(z);
        quadData[at(ModelsVertices.COLOR)] = -1;
        return this;
    }

    @Override
    public VertexConsumer setColor(int r, int g, int b, int a) {
        quadData[at(ModelsVertices.COLOR)] = (a & 0xFF) << 24 | (b & 0xFF) << 16 | (g & 0xFF) << 8 | (r & 0xFF);
        return this;
    }

    @Override
    public VertexConsumer setColor(int argb) {
        quadData[at(ModelsVertices.COLOR)] = ModelsVertices.abgr(argb);
        return this;
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        quadData[at(ModelsVertices.UV0)] = Float.floatToRawIntBits(u);
        quadData[at(ModelsVertices.UV0 + 1)] = Float.floatToRawIntBits(v);
        return this;
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        return this;
    }

    @Override
    public VertexConsumer setUv2(int u, int v) {
        quadData[at(ModelsVertices.UV2)] = (u & 0xFFFF) | (v & 0xFFFF) << 16;
        return this;
    }

    @Override
    public VertexConsumer setUv3(float u, float v) {
        return this;
    }

    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        quadData[at(ModelsVertices.NORMAL)] = ModelsVertices.packNormal(x, y, z);
        return this;
    }

    @Override
    public VertexConsumer setLineWidth(float width) {
        return this;
    }

    /** The end of a vertex; the end of the fourth gives the quad. */
    @Override
    public void universalcraft$endVertex() {
        if (!started) return;
        started = false;
        if (++vertexIndex == 4) {
            quadConsumer.accept(new ModelsBakedQuad(quadData, tintIndex, direction, sprite, shade, hasAmbientOcclusion));
            vertexIndex = 0;
            quadData = new int[ModelsVertices.STRIDE * 4];
        }
    }

    public void setDirection(Direction direction) {
        this.direction = direction;
    }

    public void setSprite(TextureAtlasSprite sprite) {
        this.sprite = sprite;
    }

    public void setTintIndex(int tintIndex) {
        this.tintIndex = tintIndex;
    }

    public void setShade(boolean shade) {
        this.shade = shade;
    }

    public void setHasAmbientOcclusion(boolean hasAmbientOcclusion) {
        this.hasAmbientOcclusion = hasAmbientOcclusion;
    }

    /** Keeps the last quad baked. */
    public static class Buffered extends QuadBakingVertexConsumer {
        private final ModelsBakedQuad[] output;

        public Buffered() {
            this(new ModelsBakedQuad[1]);
        }

        private Buffered(ModelsBakedQuad[] output) {
            super(q -> output[0] = q);
            this.output = output;
        }

        public ModelsBakedQuad getQuad() {
            universalcraft$endVertex();
            ModelsBakedQuad q = output[0];
            if (q == null) throw new IllegalStateException("No quad has been emitted. Vertices in buffer: " + 0);
            output[0] = null;
            return q;
        }
    }
}
