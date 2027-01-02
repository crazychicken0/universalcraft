package dev.universalcraft.neo.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** NeoForge's OnDatapackSyncEvent, for a player who joins. */
@Mixin(PlayerList.class)
abstract class PlayerListMixin {
    @Inject(method = "placeNewPlayer", at = @At("TAIL"))
    private void universalcraft$syncData(CallbackInfo info, @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) ServerPlayer player) {
        dev.universalcraft.neo.NeoDataEvents.datapackSync(this, player);
    }
}
