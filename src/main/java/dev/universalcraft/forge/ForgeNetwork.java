package dev.universalcraft.forge;

import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/** Carries Forge channels over Fabric's networking: each channel is one play payload type both ways. */
public final class ForgeNetwork {
    private static final Set<ResourceLocation> OPEN = new HashSet<>();

    private ForgeNetwork() { }

    /** The raw bytes of one Forge message. */
    public record Payload(CustomPacketPayload.Type<Payload> type, byte[] data) implements CustomPacketPayload { }

    @FunctionalInterface
    public interface Receiver {
        void receive(byte[] data, NetworkDirection direction, ServerPlayer sender, RegistryAccess registries);
    }

    public static synchronized Channel open(ResourceLocation name, Receiver receiver) {
        if (!OPEN.add(name)) throw new IllegalStateException("Network channel " + name + " is already registered");
        CustomPacketPayload.Type<Payload> type = new CustomPacketPayload.Type<>(name);
        StreamCodec<RegistryFriendlyByteBuf, Payload> codec = StreamCodec.of(
                (buf, payload) -> buf.writeBytes(payload.data()),
                buf -> {
                    byte[] data = new byte[buf.readableBytes()];
                    buf.readBytes(data);
                    return new Payload(type, data);
                });
        ForgeGame.registerPlay(type, codec);
        ServerPlayNetworking.registerGlobalReceiver(type, (payload, context) ->
                receiver.receive(payload.data(), NetworkDirection.PLAY_TO_SERVER, context.player(), context.server().registryAccess()));
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) ForgeNetworkClient.open(type, receiver);
        return new Channel(type);
    }

    public static Collection<ServerPlayer> players(PacketDistributor.PacketTarget target) {
        return target.players();
    }

    public static final class Channel {
        private final CustomPacketPayload.Type<Payload> type;

        Channel(CustomPacketPayload.Type<Payload> type) {
            this.type = type;
        }

        /** Players without the mod's channel get nothing, as Forge would not have let them join. */
        public void toPlayer(ServerPlayer player, byte[] data) {
            if (ServerPlayNetworking.canSend(player, type)) ServerPlayNetworking.send(player, new Payload(type, data));
        }

        public boolean canSend(ServerPlayer player) {
            return ServerPlayNetworking.canSend(player, type);
        }

        public void toServer(byte[] data) {
            if (FabricLoader.getInstance().getEnvironmentType() != EnvType.CLIENT) throw new IllegalStateException("Only a client can send to the server");
            ForgeNetworkClient.send(new Payload(type, data));
        }

        public boolean canSendToServer() {
            return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT && ForgeNetworkClient.canSend(type);
        }
    }
}
