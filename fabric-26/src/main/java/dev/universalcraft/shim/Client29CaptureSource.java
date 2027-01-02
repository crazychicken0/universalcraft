package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.rendertype.RenderType;

/**
 * A MultiBufferSource.BufferSource ({@link RenderBufferSource}) over a {@link RenderCapture}, for 26.4: what is written
 * is recorded, and ending a batch hands it to the frame's collector, which draws it later in the frame where the old
 * buffer source drew it at once. Used for the level renderer's buffers during the world drawing events UniversalCraft
 * posts (Client29Highlights).
 */
public final class Client29CaptureSource extends RenderBufferSource {
    private final RenderCapture capture;
    private RenderType last;

    public Client29CaptureSource(RenderCapture capture) {
        this.capture = capture;
    }

    /** Where what is written ends up, for what is submitted whole. */
    public net.minecraft.client.renderer.SubmitNodeCollector collector() {
        return capture.collector();
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        last = type;
        return capture.getBuffer(type);
    }

    @Override
    public void endBatch() {
        capture.submit();
    }

    @Override
    public void endBatch(RenderType type) {
        capture.submit(type);
    }

    @Override
    public void endLastBatch() {
        if (last != null) capture.submit(last);
    }
}
