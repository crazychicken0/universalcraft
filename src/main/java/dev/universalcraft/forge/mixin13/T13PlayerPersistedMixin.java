package dev.universalcraft.forge.mixin13;

import dev.universalcraft.forge.T13Persistent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * tinkers13: as Forge's ServerPlayer.restoreFrom did, the "PlayerPersisted" part of the old player's persistent data
 * (Player.PERSISTED_NBT_TAG) goes to the new player on respawn and on return from the End.
 */
@Mixin(ServerPlayer.class)
abstract class T13PlayerPersistedMixin {
    @Inject(method = "restoreFrom", at = @At("TAIL"))
    private void universalcraft$keepPersisted(ServerPlayer old, boolean keepEverything, CallbackInfo ci) {
        CompoundTag data = T13Persistent.of(old);
        if (data.contains("PlayerPersisted")) T13Persistent.of((ServerPlayer) (Object) this).put("PlayerPersisted", data.get("PlayerPersisted"));
    }
}
