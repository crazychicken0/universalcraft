package dev.universalcraft.forge.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Forge's PlayerEvent.Clone, once the new player has copied the old one; wasDeath unless leaving the End. */
@Mixin(ServerPlayer.class)
abstract class ForgePlayerCloneMixin {
    @Inject(method = "restoreFrom", at = @At("TAIL"))
    private void universalcraft$clone(ServerPlayer old, boolean keepEverything, CallbackInfo info) {
        MinecraftForge.EVENT_BUS.post(new PlayerEvent.Clone((ServerPlayer) (Object) this, old, !keepEverything));
    }
}