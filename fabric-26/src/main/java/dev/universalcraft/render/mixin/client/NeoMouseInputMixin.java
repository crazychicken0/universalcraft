package dev.universalcraft.render.mixin.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.universalcraft.shim.InputKeys;
import dev.universalcraft.shim.NeoTicks;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import net.neoforged.bus.api.ICancellableEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** NeoForge's InputEvent.MouseButton: before the game takes a button, which a mod may keep from it, and after. */
@Mixin(MouseHandler.class)
abstract class NeoMouseInputMixin {
    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void universalcraft$preButton(long window, MouseButtonInfo info, int action, CallbackInfo ci) {
        var event = NeoTicks.post("client.event.InputEvent$MouseButton$Pre", InputKeys.button(info),
                action == InputConstants.PRESS ? 1 : 0, InputKeys.buttonMods(info));
        if (event instanceof ICancellableEvent cancellable && cancellable.isCanceled()) ci.cancel();
    }

    @Inject(method = "onButton", at = @At("TAIL"))
    private void universalcraft$postButton(long window, MouseButtonInfo info, int action, CallbackInfo ci) {
        NeoTicks.post("client.event.InputEvent$MouseButton$Post", InputKeys.button(info),
                action == InputConstants.PRESS ? 1 : 0, InputKeys.buttonMods(info));
    }
}