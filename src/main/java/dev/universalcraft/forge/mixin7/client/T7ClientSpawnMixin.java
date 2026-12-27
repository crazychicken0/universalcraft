package dev.universalcraft.forge.mixin7.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.universalcraft.forge.ForgeSpawnData;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The client half of Forge's entity spawn packet (see ForgeSpawnData): an entity type's custom client factory makes
 * the entity, and its extra spawn data is read once the packet has placed it, before it joins the level.
 */
@Mixin(ClientPacketListener.class)
abstract class T7ClientSpawnMixin {
    @Shadow private ClientLevel level;

    @Inject(method = "createEntityFromPacket", at = @At("HEAD"), cancellable = true)
    private void universalcraft$customClientFactory(ClientboundAddEntityPacket packet, CallbackInfoReturnable<Entity> cir) {
        Entity made = ForgeSpawnData.create(packet, level);
        if (made != null) cir.setReturnValue(made);
    }

    @WrapOperation(method = "handleAddEntity", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;recreateFromPacket(Lnet/minecraft/network/protocol/game/ClientboundAddEntityPacket;)V"))
    private void universalcraft$readSpawnData(Entity entity, ClientboundAddEntityPacket packet, Operation<Void> original) {
        original.call(entity, packet);
        ForgeSpawnData.read(entity, packet);
    }
}