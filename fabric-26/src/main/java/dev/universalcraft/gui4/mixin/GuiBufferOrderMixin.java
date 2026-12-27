package dev.universalcraft.gui4.mixin;

import dev.universalcraft.shim.GuiBufferSource;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * GuiGraphics of before 26.1 ended the batches of its buffer source after each of its own draws, so what an old mod
 * wrote into it was drawn before whatever came next. Here what is open is ended before the game adds the next thing.
 */
@Mixin(GuiRenderState.class)
abstract class GuiBufferOrderMixin {
    @Inject(method = {"addItem", "addText", "addPicturesInPictureState", "addGuiElement", "addBlitToCurrentLayer", "addGlyphToCurrentLayer"}, at = @At("HEAD"))
    private void universalcraft$endBuffersFirst(CallbackInfo info) {
        GuiBufferSource.flushBefore((GuiRenderState) (Object) this);
    }
}
