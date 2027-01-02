package dev.universalcraft.render.mixin;

import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollection;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A converted renderer can hand over a model it never got, which the game only notices when the frame is drawn, long
 * after the renderer returned. Nothing is drawn for it, and the log says once who asked.
 */
@Mixin(SubmitNodeCollection.class)
abstract class NoModelMixin {
    @Unique
    private static boolean universalcraft$reported;

    @Inject(method = "submitModel", at = @At("HEAD"), cancellable = true)
    private void universalcraft$skipNoModel(CallbackInfo info, @com.llamalad7.mixinextras.sugar.Local(argsOnly = true, ordinal = 0) Model<?> model) {
        if (model != null) return;
        info.cancel();
        if (universalcraft$reported) return;
        universalcraft$reported = true;
        LoggerFactory.getLogger("UniversalCraft").error("A mod's renderer submitted no model; it is not drawn", new Throwable());
    }
}
