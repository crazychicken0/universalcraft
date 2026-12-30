package dev.universalcraft.neo;

import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Client-only half of {@link NeoPayloadFabric}. */
public final class NeoPayloadFabricClient {
    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft");

    private NeoPayloadFabricClient() { }

    static void registerReceiver(NeoPayloadFabric.Registered reg) {
        if (reg.protocol() == NeoPayloadRegistry.Protocol.PLAY) {
            ClientPlayNetworking.registerGlobalReceiver(reg.type(), (payload, ctx) -> {
                Minecraft mc = ctx.client();
                Object neoCtx = NeoPayloadFabric.createContext(
                        ctx.player(),
                        ctx.responseSender(),
                        null,
                        mc.getConnection(),
                        PacketFlow.CLIENTBOUND,
                        ConnectionProtocol.PLAY,
                        mc,
                        mc.isSameThread());
                NeoPayloadFabric.dispatch("client", reg, payload, neoCtx, mc);
            });
        } else {
            ClientConfigurationNetworking.registerGlobalReceiver(reg.type(), (payload, ctx) -> {
                Minecraft mc = ctx.client();
                Object neoCtx = NeoPayloadFabric.createContext(
                        null,
                        ctx.responseSender(),
                        null,
                        ctx.packetListener(),
                        PacketFlow.CLIENTBOUND,
                        ConnectionProtocol.CONFIGURATION,
                        mc,
                        mc.isSameThread());
                NeoPayloadFabric.dispatch("client", reg, payload, neoCtx, mc);
            });
        }
    }

    public static void sendToServer(CustomPacketPayload payload) {
        if (payload == null) return;
        try {
            if (ClientPlayNetworking.canSend(payload.type())) {
                ClientPlayNetworking.send(payload);
                NeoPayloadFabric.logSend("client", payload);
                return;
            }
        } catch (IllegalArgumentException ignored) {
            // Payload type is not registered with Fabric's PayloadTypeRegistry.
        }
        String id = payload.type().id().toString();
        if (NeoPayloadRegistry.shouldWarnUnwired(id)) {
            LOG.warn("UniversalCraft: NeoForge payload {} is not registered with Fabric networking yet; skipped", id);
        }
    }
}
