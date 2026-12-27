package dev.universalcraft.neo.mixin.client;

import dev.universalcraft.neo.NeoHooks;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void universalcraft$tickPre(CallbackInfo info) {
        NeoHooks.post(ClientTickEvent.Pre.class, ClientTickEvent.Pre::new);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void universalcraft$tickPost(CallbackInfo info) {
        NeoHooks.post(ClientTickEvent.Post.class, ClientTickEvent.Post::new);
    }
}
