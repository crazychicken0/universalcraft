package dev.universalcraft.forge.mixin6;

import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.PlayerList;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.OnDatapackSyncEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Forge's OnDatapackSyncEvent, at Forge's two places in PlayerList: as a player joins, just before the recipes are
 * sent to them, and after a reload, just before the tags are sent to everyone.
 */
@Mixin(PlayerList.class)
abstract class ForgeDatapackSyncMixin {
    @Inject(method = "placeNewPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;getRecipeManager()Lnet/minecraft/world/item/crafting/RecipeManager;", ordinal = 0))
    private void universalcraft$syncJoining(Connection connection, ServerPlayer player, CommonListenerCookie cookie, CallbackInfo ci) {
        MinecraftForge.EVENT_BUS.post(new OnDatapackSyncEvent((PlayerList) (Object) this, player));
    }

    @Inject(method = "reloadResources", at = @At(value = "INVOKE", target = "Lnet/minecraft/tags/TagNetworkSerialization;serializeTagsToNetwork(Lnet/minecraft/core/LayeredRegistryAccess;)Ljava/util/Map;"))
    private void universalcraft$syncReloaded(CallbackInfo ci) {
        MinecraftForge.EVENT_BUS.post(new OnDatapackSyncEvent((PlayerList) (Object) this, null));
    }
}
