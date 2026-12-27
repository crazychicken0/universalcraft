package dev.universalcraft.shim;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;

/**
 * Stands for the GUI render types that 1.21.6 removed (RenderType.gui(), guiTextured(texture)...). Old GUI code only
 * hands them to GuiGraphics, which GuiDraw turns into the GUI pipeline they meant. They cannot draw a mesh: if a mod
 * uses one for world drawing, that fails loudly instead of drawing something else.
 */
public final class GuiRenderType extends RenderType {
    private final RenderPipeline pipeline;

    GuiRenderType(String name, RenderPipeline pipeline) {
        super("universalcraft_" + name, 1536, false, false, () -> {}, () -> {});
        this.pipeline = pipeline;
    }

    @Override public RenderPipeline pipeline() { return pipeline; }
    @Override public VertexFormat format() { return pipeline.getVertexFormat(); }
    @Override public VertexFormat.Mode mode() { return pipeline.getVertexFormatMode(); }

    @Override public void draw(MeshData mesh) {
        mesh.close();
        throw new UnsupportedOperationException(this + " is an old GUI render type; since 1.21.6 only GuiGraphics can draw it");
    }
}
