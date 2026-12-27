package dev.universalcraft.shim;

import net.minecraft.client.renderer.rendertype.RenderType;

/**
 * MultiBufferSource.BufferSource, which 26.4 no longer has (class rule in gui4-26.rules): the buffers of before 26.1
 * that drew what was written into them when a batch was ended. MultiBufferSource itself is {@link RenderBuffers}. The
 * only ones on 26.4 are those UniversalCraft hands out; {@link GuiBufferSource} is the one for GUI drawing.
 */
public abstract class RenderBufferSource implements RenderBuffers {
    /** Draws everything written so far. */
    public abstract void endBatch();

    /** Draws what was written for one render type. */
    public abstract void endBatch(RenderType type);

    /** Draws what was written for the render type asked for last. */
    public abstract void endLastBatch();
}
