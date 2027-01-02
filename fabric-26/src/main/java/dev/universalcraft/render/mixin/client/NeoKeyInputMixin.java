package dev.universalcraft.render.mixin.client;

import dev.universalcraft.shim.InputKeys;
import dev.universalcraft.shim.NeoTicks;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** NeoForge's InputEvent.Key, after the game has taken a key; with GLFW's numbers, which the mods know. */
@Mixin(KeyboardHandler.class)
abstract class NeoKeyInputMixin {
    @Inject(method = "keyPress", at = @At("TAIL"))
    private void universalcraft$key(long window, int action, KeyEvent event, CallbackInfo ci) {
        NeoTicks.post("client.event.InputEvent$Key", InputKeys.key(event), InputKeys.scancode(event),
                InputKeys.pressAction(window, action, event), InputKeys.mods(event));
    }
}