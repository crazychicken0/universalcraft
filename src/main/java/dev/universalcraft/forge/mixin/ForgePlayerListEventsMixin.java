package dev.universalcraft.forge.mixin;

import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Forge's PlayerLoggedInEvent (after joining), PlayerLoggedOutEvent (before leaving) and PlayerRespawnEvent. */
@Mixin(PlayerList.class)
abstract class ForgePlayerListEventsMixin {
    @Inject(method = "placeNewPlayer", at = @At("TAIL"))
    private void universalcraft$loggedIn(Connection connection, ServerPlayer player, CommonListenerCookie cookie, CallbackInfo info) {
        MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedInEvent(player));
    }

    @Inject(method = "remove", at = @At("HEAD"))
    private void universalcraft$loggedOut(ServerPlayer player, CallbackInfo info) {
        MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedOutEvent(player));
    }

    @Inject(method = "respawn", at = @At("RETURN"))
    private void universalcraft$respawn(ServerPlayer old, boolean keepAllPlayerData, Entity.RemovalReason reason, CallbackInfoReturnable<ServerPlayer> info) {
        MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerRespawnEvent(info.getReturnValue(), keepAllPlayerData));
    }
}