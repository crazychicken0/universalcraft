package dev.universalcraft.shim;

import java.util.function.Function;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.resources.ResourceLocation;

/** Lets tests outside this package stand in for what needs a running client. */
public final class Gui3TestAccess {
    private Gui3TestAccess() {}

    public static void textures(Function<ResourceLocation, TextureSetup> lookup) { GuiImmediate.TEXTURES = lookup; }

    /** The pipeline of a recorded immediate-mode draw, its vertices built through {@code consumer}. */
    public static com.mojang.blaze3d.pipeline.RenderPipeline pipelineOf(Object element) {
        return ((GuiImmediate.Quads) element).pipeline();
    }
}
