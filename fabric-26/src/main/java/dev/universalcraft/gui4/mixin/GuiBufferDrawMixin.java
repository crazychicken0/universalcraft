package dev.universalcraft.gui4.mixin;

import dev.universalcraft.shim.GuiBufferPictures;
import dev.universalcraft.shim.GuiBufferSource;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The frame's GUI is drawn: batches old mods left open in GUI buffer sources are ended first, as GuiGraphics ended
 * them at the end of a frame; afterwards the frame's pictures give back their textures (GuiBufferPictures).
 */
@Mixin(GuiRenderer.class)
abstract class GuiBufferDrawMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void universalcraft$endBuffers(CallbackInfo info) {
        GuiBufferSource.flushAll();
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void universalcraft$freePictures(CallbackInfo info) {
        GuiBufferPictures.endFrame();
    }
}
