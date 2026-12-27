package dev.universalcraft.forge.mixin7;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.universalcraft.forge.ForgeSpawnData;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.Consumer;

/**
 * Where the server sends a player an entity's spawn packet, the extra spawn data of a packet made by
 * NetworkHooks.getEntitySpawningPacket goes first, in the same bundle (see ForgeSpawnData).
 */
@Mixin(ServerEntity.class)
abstract class T7ServerEntityMixin {
    @WrapOperation(method = "sendPairingData", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;getAddEntityPacket(Lnet/minecraft/server/level/ServerEntity;)Lnet/minecraft/network/protocol/Packet;"))
    private Packet<ClientGamePacketListener> universalcraft$spawnData(Entity entity, ServerEntity self, Operation<Packet<ClientGamePacketListener>> original,
                                                                      @Local(argsOnly = true) ServerPlayer player,
                                                                      @Local(argsOnly = true) Consumer<Packet<ClientGamePacketListener>> out) {
        Packet<ClientGamePacketListener> spawn = original.call(entity, self);
        Packet<ClientGamePacketListener> data = ForgeSpawnData.payloadFor(entity, player);
        if (data != null) out.accept(data);
        return spawn;
    }
}