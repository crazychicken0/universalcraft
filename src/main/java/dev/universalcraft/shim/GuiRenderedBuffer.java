package dev.universalcraft.shim;

/**
 * Stands in for BufferBuilder.RenderedBuffer (removed in 1.21): what BufferBuilder.end() handed to
 * BufferUploader.drawWithShader. Here it carries the finished mesh of a GUI immediate-mode draw (see GuiImmediate).
 */
public final class GuiRenderedBuffer {
    final GuiImmediateMesh mesh;

    GuiRenderedBuffer(GuiImmediateMesh mesh) { this.mesh = mesh; }

    public GuiImmediateMesh mesh() { return mesh; }
}
