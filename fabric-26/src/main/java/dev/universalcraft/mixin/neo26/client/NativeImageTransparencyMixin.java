package dev.universalcraft.mixin.neo26.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Transparency;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Older mod block models can carry UVs outside [0, 16] (valid in 1.21.1). 26.4's FaceBakery calls
 * {@link NativeImage#computeTransparency(int, int, int, int)} with those coordinates and throws, leaving the model
 * missing (purple-black). Clamp out-of-bounds rectangles to the image bounds instead.
 */
@Mixin(NativeImage.class)
public abstract class NativeImageTransparencyMixin {
    @Shadow @Final private int width;
    @Shadow @Final private int height;
    @Shadow public abstract Transparency computeTransparency(int x0, int y0, int x1, int y1);

    @Inject(method = "computeTransparency(IIII)Lcom/mojang/blaze3d/platform/Transparency;", at = @At("HEAD"), cancellable = true)
    private void universalcraft$clampBounds(int x0, int y0, int x1, int y1, CallbackInfoReturnable<Transparency> cir) {
        if (x0 >= 0 && y0 >= 0 && x1 <= this.width && y1 <= this.height) return;
        int cx0 = Math.clamp(x0, 0, this.width);
        int cy0 = Math.clamp(y0, 0, this.height);
        int cx1 = Math.clamp(x1, 0, this.width);
        int cy1 = Math.clamp(y1, 0, this.height);
        if (cx0 >= cx1 || cy0 >= cy1) {
            cir.setReturnValue(Transparency.NONE);
            return;
        }
        cir.setReturnValue(this.computeTransparency(cx0, cy0, cx1, cy1));
    }
}
