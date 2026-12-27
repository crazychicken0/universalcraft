package dev.universalcraft.forge;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraftforge.network.NetworkDirection;

/** The client half of {@link ForgeNetwork}; loaded only on a client. */
final class ForgeNetworkClient {
    private ForgeNetworkClient() { }

    static void open(CustomPacketPayload.Type<ForgeNetwork.Payload> type, ForgeNetwork.Receiver receiver) {
        ClientPlayNetworking.registerGlobalReceiver(type, (payload, context) ->
                receiver.receive(payload.data(), NetworkDirection.PLAY_TO_CLIENT, null, context.player().registryAccess()));
    }

    static void send(ForgeNetwork.Payload payload) {
        if (ClientPlayNetworking.canSend(payload.type())) ClientPlayNetworking.send(payload);
    }

    static boolean canSend(CustomPacketPayload.Type<?> type) {
        return ClientPlayNetworking.canSend(type);
    }
}
