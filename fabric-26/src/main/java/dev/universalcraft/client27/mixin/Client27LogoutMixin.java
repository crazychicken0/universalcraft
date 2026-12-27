package dev.universalcraft.client27.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.common.MinecraftForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Forge's ForgeHooksClient.firePlayerLogout, at its place in Minecraft's leaving of a world: after the game renderer is
 * reset, just before the game mode is dropped. The copy for 26.4, where disconnect took a third flag.
 */
@Mixin(Minecraft.class)
public abstract class Client27LogoutMixin {
    @Shadow public MultiPlayerGameMode gameMode;
    @Shadow public LocalPlayer player;

    @Inject(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;ZZ)V",
            at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;gameMode:Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;", opcode = org.objectweb.asm.Opcodes.PUTFIELD, ordinal = 0))
    private void universalcraft$loggingOut(CallbackInfo info) {
        LocalPlayer player = this.player;
        MinecraftForge.EVENT_BUS.post(new ClientPlayerNetworkEvent.LoggingOut(gameMode, player,
                player != null && player.connection != null ? player.connection.getConnection() : null));
    }
}
