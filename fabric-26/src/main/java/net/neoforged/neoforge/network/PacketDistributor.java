package net.neoforged.neoforge.network;

import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * NeoForge's PacketDistributor over Fabric networking. Registered payloads are sent normally; payloads whose
 * RegisterPayloadHandlersEvent handler is not yet wired to Fabric are skipped with a one-time warning instead of
 * failing Netty's encoder with ClassCastException (DiscardedPayload) and disconnecting the player.
 */
public final class PacketDistributor {
    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft");
    private static final Set<Identifier> WARNED = ConcurrentHashMap.newKeySet();

    private PacketDistributor() { }

    public static void sendToPlayer(ServerPlayer player, CustomPacketPayload message, CustomPacketPayload... payloads) {
        sendOne(player, message);
        for (CustomPacketPayload p : payloads) sendOne(player, p);
    }

    public static void sendToPlayersInDimension(ServerLevel level, CustomPacketPayload message, CustomPacketPayload... payloads) {
        for (ServerPlayer player : level.players()) sendToPlayer(player, message, payloads);
    }

    public static void sendToPlayersNear(ServerLevel level, ServerPlayer excluded, double x, double y, double z,
            double radius, CustomPacketPayload message, CustomPacketPayload... payloads) {
        double r2 = radius * radius;
        for (ServerPlayer player : level.players()) {
            if (player != excluded && player.distanceToSqr(x, y, z) <= r2) sendToPlayer(player, message, payloads);
        }
    }

    public static void sendToAllPlayers(CustomPacketPayload message, CustomPacketPayload... payloads) {
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) sendToPlayer(player, message, payloads);
    }

    public static void sendToPlayersTrackingEntity(Entity entity, CustomPacketPayload message, CustomPacketPayload... payloads) {
        if (entity.level() instanceof ServerLevel level) {
            for (ServerPlayer player : level.players()) {
                if (player != entity) sendToPlayer(player, message, payloads);
            }
        }
    }

    public static void sendToPlayersTrackingEntityAndSelf(Entity entity, CustomPacketPayload message, CustomPacketPayload... payloads) {
        if (entity.level() instanceof ServerLevel level) {
            for (ServerPlayer player : level.players()) sendToPlayer(player, message, payloads);
        }
    }

    public static void sendToPlayersTrackingChunk(ServerLevel level, ChunkPos chunkPos, CustomPacketPayload message,
            CustomPacketPayload... payloads) {
        for (ServerPlayer player : level.players()) sendToPlayer(player, message, payloads);
    }

    public static void sendToServer(CustomPacketPayload message, CustomPacketPayload... payloads) {
        if (FabricLoader.getInstance().getEnvironmentType() != EnvType.CLIENT) return;
        warnUnwired(message);
        for (CustomPacketPayload p : payloads) warnUnwired(p);
    }

    private static void sendOne(ServerPlayer player, CustomPacketPayload payload) {
        if (payload == null) return;
        try {
            if (ServerPlayNetworking.canSend(player, payload.type())) {
                ServerPlayNetworking.send(player, payload);
                return;
            }
        } catch (IllegalArgumentException ignored) {
            // Payload type is not registered with Fabric's PayloadTypeRegistry yet.
        }
        warnUnwired(payload);
    }

    private static void warnUnwired(CustomPacketPayload payload) {
        if (payload == null) return;
        Identifier id = payload.type().id();
        if (WARNED.add(id)) {
            LOG.warn("UniversalCraft: NeoForge payload {} is not registered with Fabric networking yet; skipped", id);
        }
    }
}
