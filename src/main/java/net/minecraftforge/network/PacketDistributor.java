package net.minecraftforge.network;

import dev.universalcraft.forge.ForgeGame;
import net.minecraft.network.protocol.Packet;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Supplier;

/** Who a message goes to. NEAR and NMLIST are not offered. */
public class PacketDistributor<T> {
    public static final PacketDistributor<ServerPlayer> PLAYER = new PacketDistributor<>((d, p) -> List.of(p.get()), NetworkDirection.PLAY_TO_CLIENT);
    public static final PacketDistributor<ResourceKey<Level>> DIMENSION = new PacketDistributor<>((d, key) -> {
        ServerLevel level = server().getLevel(key.get());
        return level == null ? List.of() : ForgeGame.players(level);
    }, NetworkDirection.PLAY_TO_CLIENT);
    public static final PacketDistributor<Void> ALL = new PacketDistributor<>((d, v) -> PlayerLookup.all(server()), NetworkDirection.PLAY_TO_CLIENT);
    public static final PacketDistributor<Void> SERVER = new PacketDistributor<>((d, v) -> List.of(), NetworkDirection.PLAY_TO_SERVER);
    public static final PacketDistributor<Entity> TRACKING_ENTITY = new PacketDistributor<>((d, e) -> PlayerLookup.tracking(e.get()), NetworkDirection.PLAY_TO_CLIENT);
    public static final PacketDistributor<Entity> TRACKING_ENTITY_AND_SELF = new PacketDistributor<>((d, e) -> {
        List<ServerPlayer> out = new ArrayList<>(PlayerLookup.tracking(e.get()));
        if (e.get() instanceof ServerPlayer self && !out.contains(self)) out.add(self);
        return out;
    }, NetworkDirection.PLAY_TO_CLIENT);
    public static final PacketDistributor<LevelChunk> TRACKING_CHUNK = new PacketDistributor<>((d, c) ->
            PlayerLookup.tracking((ServerLevel) c.get().getLevel(), c.get().getPos()), NetworkDirection.PLAY_TO_CLIENT);

    private final BiFunction<PacketDistributor<T>, Supplier<T>, Collection<ServerPlayer>> players;
    private final NetworkDirection direction;

    private PacketDistributor(BiFunction<PacketDistributor<T>, Supplier<T>, Collection<ServerPlayer>> players, NetworkDirection direction) {
        this.players = players;
        this.direction = direction;
    }

    private static MinecraftServer server() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) throw new IllegalStateException("No server is running to send to");
        return server;
    }

    public PacketTarget with(Supplier<T> input) {
        return new PacketTarget(() -> players.apply(this, input), direction);
    }

    public PacketTarget noArg() {
        return new PacketTarget(() -> players.apply(this, () -> null), direction);
    }

    public static class PacketTarget {
        private final Supplier<Collection<ServerPlayer>> players;
        private final NetworkDirection direction;

        PacketTarget(Supplier<Collection<ServerPlayer>> players, NetworkDirection direction) {
            this.players = players;
            this.direction = direction;
        }

        public void send(Packet<?> packet) {
            if (direction == NetworkDirection.PLAY_TO_SERVER) throw new UnsupportedOperationException("UniversalCraft: sending a game packet to the server this way is not supported");
            for (ServerPlayer player : players.get()) player.connection.send(packet);
        }

        public NetworkDirection getDirection() {
            return direction;
        }

        /** Who this target reaches now. */
        public Collection<ServerPlayer> players() {
            return players.get();
        }
    }
}
