package dev.universalcraft.forge.mixin7;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.universalcraft.forge.ForgeMenus;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/** While NetworkHooks.openScreen opens a menu, its data goes in one bundle with the open screen packet (see ForgeMenus). */
@Mixin(ServerPlayer.class)
abstract class T7OpenMenuMixin {
    @WrapOperation(method = "openMenu", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;send(Lnet/minecraft/network/protocol/Packet;)V"))
    private void universalcraft$menuData(ServerGamePacketListenerImpl connection, Packet<?> packet, Operation<Void> original) {
        Packet<ClientGamePacketListener> data = packet instanceof ClientboundOpenScreenPacket open
                ? ForgeMenus.payloadFor((ServerPlayer) (Object) this, open.getContainerId()) : null;
        if (data == null) {
            original.call(connection, packet);
            return;
        }
        @SuppressWarnings("unchecked")
        Packet<? super ClientGamePacketListener> screen = (Packet<? super ClientGamePacketListener>) packet;
        original.call(connection, new ClientboundBundlePacket(List.of(data, screen)));
    }
}