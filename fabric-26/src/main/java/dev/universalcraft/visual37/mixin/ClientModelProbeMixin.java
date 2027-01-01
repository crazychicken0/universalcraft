package dev.universalcraft.visual37.mixin;

import dev.universalcraft.client.ClientModelProbe;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.server.packs.resources.ReloadInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;
import java.util.function.Consumer;

/** Attach the opt-in model scan to the client's actual resource reload future. */
@Mixin(LoadingOverlay.class)
public abstract class ClientModelProbeMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void universalcraft$watchInitialModels(Minecraft client, ReloadInstance reload,
            Consumer<Optional<Throwable>> onFinish, boolean fadeIn, CallbackInfo ci) {
        ClientModelProbe.onReload(client, reload);
    }
}
