package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.VertexConsumer;

/**
 * VertexConsumer for mods' own implementations made before 26.4 (rule "implement" in neo1211-26.rules): defaults for
 * the methods they could not have known, which the game would otherwise fail on as abstract.
 */
public interface OldVertexConsumer extends VertexConsumer {
    @Override
    default VertexConsumer setColor(int color) {
        return setColor(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, color >>> 24);
    }

    @Override
    default VertexConsumer setUv3(float u, float v) {
        return this;
    }

    @Override
    default VertexConsumer setLineWidth(float width) {
        return this;
    }
}
