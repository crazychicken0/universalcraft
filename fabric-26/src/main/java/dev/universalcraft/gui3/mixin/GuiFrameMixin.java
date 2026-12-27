package dev.universalcraft.gui3.mixin;

import dev.universalcraft.shim.GuiImmediate;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** GuiFrameMixin for 26.4: the frame's GUI is extracted into one GuiGraphicsExtractor. */
@Mixin(GuiGraphicsExtractor.class)
abstract class GuiFrameMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void universalcraft$frame(CallbackInfo info) {
        GuiImmediate.frame((GuiGraphicsExtractor) (Object) this);
    }
}
