package dev.universalcraft.gui4.mixin;

import dev.universalcraft.shim.GuiBufferSource;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The extractor of the frame's GUI, for MultiBufferSource.immediate in screens (GuiBuffers). */
@Mixin(GuiGraphicsExtractor.class)
abstract class GuiBufferFrameMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void universalcraft$bufferFrame(CallbackInfo info) {
        GuiBufferSource.frame((GuiGraphicsExtractor) (Object) this);
    }
}
