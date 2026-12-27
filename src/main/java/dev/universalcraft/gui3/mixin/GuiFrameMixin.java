package dev.universalcraft.gui3.mixin;

import dev.universalcraft.shim.GuiImmediate;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The game makes one GuiGraphics per frame, before the HUD and the screen record into it: from then on old mods'
 * immediate-mode GUI drawing (GuiImmediate) records into it too.
 */
@Mixin(GuiGraphics.class)
abstract class GuiFrameMixin {
    @Inject(method = "<init>(Lnet/minecraft/client/Minecraft;Lorg/joml/Matrix3x2fStack;Lnet/minecraft/client/gui/render/state/GuiRenderState;)V", at = @At("RETURN"))
    private void universalcraft$frame(CallbackInfo info) {
        GuiImmediate.frame((GuiGraphics) (Object) this);
    }
}
