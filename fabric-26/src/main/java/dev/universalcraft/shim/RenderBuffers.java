package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.rendertype.RenderType;

/**
 * MultiBufferSource, which 26.4 no longer has (rule "class" in render26.rules): what mods made before 26.1 were given
 * to draw into, and called getBuffer on. On 26.4 the only ones are those UniversalCraft gives old renderers,
 * {@link RenderCapture}, which hand what was drawn to the frame's collector.
 */
public interface RenderBuffers {
    VertexConsumer getBuffer(RenderType type);
}
