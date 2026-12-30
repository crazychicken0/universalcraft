package dev.universalcraft.neo;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Carries NeoForge's {@code IEntityWithComplexSpawn} extra spawn data right after {@code ClientboundAddEntityPacket}
 * using Fabric networking so entities like Create's contraptions have their full state on the client.
 */
public final class NeoComplexSpawn {
    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft");
    public static final CustomPacketPayload.Type<Payload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("universalcraft", "neo_complex_spawn"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Payload> CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.entityId());
                buf.writeByteArray(payload.data());
            },
            buf -> new Payload(buf.readVarInt(), buf.readByteArray()));

    private static volatile boolean registered;
    private static volatile boolean lookedUp;
    private static volatile Class<?> complexInterface;
    private static volatile Method writeMethod;
    private static volatile Method readMethod;
    private static final Set<String> LOGGED_SEND = ConcurrentHashMap.newKeySet();
    private static final Set<String> LOGGED_RECV = ConcurrentHashMap.newKeySet();

    public record Payload(int entityId, byte[] data) implements CustomPacketPayload {
        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private NeoComplexSpawn() { }

    public static synchronized void registerServer() {
        if (registered) return;
        registered = true;
        PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
    }

    public static void registerClient() {
        NeoComplexSpawnClient.register();
    }

    private static boolean resolve() {
        if (lookedUp) return complexInterface != null;
        synchronized (NeoComplexSpawn.class) {
            if (lookedUp) return complexInterface != null;
            try {
                Class<?> iface = Class.forName("net.neoforged.neoforge.entity.IEntityWithComplexSpawn", false,
                        NeoComplexSpawn.class.getClassLoader());
                writeMethod = iface.getMethod("writeSpawnData", RegistryFriendlyByteBuf.class);
                readMethod = iface.getMethod("readSpawnData", RegistryFriendlyByteBuf.class);
                complexInterface = iface;
            } catch (ClassNotFoundException ignored) {
                complexInterface = null;
            } catch (NoSuchMethodException e) {
                LOG.warn("UniversalCraft: IEntityWithComplexSpawn methods unexpected: {}", e.getMessage());
                complexInterface = null;
            }
            lookedUp = true;
            return complexInterface != null;
        }
    }

    @SuppressWarnings("unchecked")
    public static void send(Entity entity, ServerPlayer player, Consumer<Packet<ClientGamePacketListener>> consumer) {
        if (entity == null || !resolve() || !complexInterface.isInstance(entity)) return;
        ByteBuf raw = Unpooled.buffer();
        try {
            RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(raw, entity.registryAccess());
            writeMethod.invoke(entity, buf);
            byte[] data = new byte[raw.readableBytes()];
            raw.readBytes(data);
            if (data.length == 0) return;
            if (!ServerPlayNetworking.canSend(player, TYPE)) return;
            Packet<?> packet = ServerPlayNetworking.getSender(player).createPacket(new Payload(entity.getId(), data));
            consumer.accept((Packet<ClientGamePacketListener>) packet);
            String name = entity.getClass().getSimpleName();
            if (LOGGED_SEND.add(name)) {
                LOG.info("UniversalCraft: server sent complex spawn data for {} ({} bytes)", name, data.length);
            }
        } catch (Throwable t) {
            Throwable cause = t.getCause() != null ? t.getCause() : t;
            LOG.error("UniversalCraft: failed writing complex spawn data for {}", entity.getClass().getName(), cause);
        } finally {
            raw.release();
        }
    }

    static void read(Entity entity, byte[] data) {
        if (entity == null || data == null || data.length == 0) return;
        if (!resolve() || !complexInterface.isInstance(entity)) return;
        ByteBuf raw = Unpooled.wrappedBuffer(data);
        try {
            RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(raw, entity.registryAccess());
            readMethod.invoke(entity, buf);
            String name = entity.getClass().getSimpleName();
            if (LOGGED_RECV.add(name)) {
                LOG.info("UniversalCraft: client applied complex spawn data for {} ({} bytes)", name, data.length);
            }
        } catch (Throwable t) {
            Throwable cause = t.getCause() != null ? t.getCause() : t;
            LOG.error("UniversalCraft: failed reading complex spawn data for {}", entity.getClass().getName(), cause);
        } finally {
            raw.release();
        }
    }
}
