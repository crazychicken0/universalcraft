package dev.universalcraft.gui3.mixin;

import dev.universalcraft.shim.GuiImmediate;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Once the GUI renderer draws the frame's GUI, nothing more can be recorded into it (see GuiImmediate). */
@Mixin(GuiRenderer.class)
abstract class GuiFrameEndMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void universalcraft$endFrame(CallbackInfo info) {
        GuiImmediate.endFrame();
    }
}
