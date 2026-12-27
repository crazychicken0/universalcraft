package dev.universalcraft.forge;

import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PlayMessages;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;

/**
 * Forge's entity spawn packet (NetworkHooks.getEntitySpawningPacket) on Fabric. Forge sent an entity of its own message
 * instead of the game's; here the game's spawn packet goes as usual, preceded in the same bundle by a payload with the
 * entity's IEntityAdditionalSpawnData (T7ServerEntityMixin). On the client the payload is kept until the spawn packet
 * is handled (T7ClientSpawnMixin): an entity type's custom client factory makes the entity, given the message, as
 * Forge's did only for these packets; the extra data is read once the packet has placed the entity, before it joins
 * the client's level, as Forge read it.
 */
public final class ForgeSpawnData {
    public static final ResourceLocation CHANNEL = ResourceLocation.fromNamespaceAndPath("universalcraft", "spawn_data");
    private static final CustomPacketPayload.Type<ForgeNetwork.Payload> TYPE = new CustomPacketPayload.Type<>(CHANNEL);
    /** The entity whose spawn packet NetworkHooks made last on this thread, with its data, for the mixin to send. */
    private static final ThreadLocal<Pending> PENDING = new ThreadLocal<>();
    /** On the client: the data of entities whose spawn packet is on its way, by entity id. */
    private static final Map<Integer, byte[]> ARRIVED = new ConcurrentHashMap<>();

    private ForgeSpawnData() { }

    private record Pending(Entity entity, byte[] data) { }

    /** Opened at start (Tinkers7Bootstrap). */
    public static void open() {
        ForgeNetwork.open(CHANNEL, ForgeSpawnData::receive);
    }

    public static Packet<ClientGamePacketListener> spawnPacket(Entity entity) {
        byte[] data = new byte[0];
        if (entity instanceof IEntityAdditionalSpawnData extra) {
            RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), entity.registryAccess());
            extra.writeSpawnData(buf);
            data = new byte[buf.readableBytes()];
            buf.readBytes(data);
        }
        PENDING.set(new Pending(entity, data));
        return new ClientboundAddEntityPacket(entity.getId(), entity.getUUID(), entity.getX(), entity.getY(), entity.getZ(),
                entity.getXRot(), entity.getYRot(), entity.getType(), 0, entity.getDeltaMovement(), entity.getYHeadRot());
    }

    /** The payload to send before this entity's spawn packet, if NetworkHooks made that packet; clears what was kept. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Packet<ClientGamePacketListener> payloadFor(Entity entity, ServerPlayer player) {
        Pending p = PENDING.get();
        PENDING.remove();
        if (p == null || p.entity() != entity || !ServerPlayNetworking.canSend(player, TYPE)) return null;
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeVarInt(entity.getId());
        buf.writeBytes(p.data());
        byte[] all = new byte[buf.readableBytes()];
        buf.readBytes(all);
        return (Packet) ServerPlayNetworking.createS2CPacket(new ForgeNetwork.Payload(TYPE, all));
    }

    private static void receive(byte[] data, NetworkDirection direction, ServerPlayer sender, RegistryAccess registries) {
        if (direction != NetworkDirection.PLAY_TO_CLIENT) return;
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.wrappedBuffer(data));
        int id = buf.readVarInt();
        byte[] rest = new byte[buf.readableBytes()];
        buf.readBytes(rest);
        ARRIVED.put(id, rest);
    }

    /** Client: the entity made by the type's custom client factory, or null to make it as the game does. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Entity create(ClientboundAddEntityPacket packet, Level level) {
        byte[] data = ARRIVED.get(packet.getId());
        if (data == null) return null;
        BiFunction factory = packet.getType() instanceof ForgeEntityTypeExt t ? t.universalcraft$clientFactory() : null;
        if (factory == null) return null;
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(data), level.registryAccess());
        return (Entity) factory.apply(new PlayMessages.SpawnEntity(packet, buf), level);
    }

    /** Client: once the spawn packet placed the entity, reads its extra spawn data, if it came with any. */
    public static void read(Entity entity, ClientboundAddEntityPacket packet) {
        byte[] data = ARRIVED.remove(packet.getId());
        if (data == null || !(entity instanceof IEntityAdditionalSpawnData extra)) return;
        extra.readSpawnData(new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(data), entity.registryAccess()));
    }

    /** EntityType.Builder.setCustomClientFactory. */
    public static <T extends Entity> EntityType.Builder<T> setCustomClientFactory(EntityType.Builder<T> builder,
                                                                                BiFunction<PlayMessages.SpawnEntity, Level, T> factory) {
        ((ForgeEntityTypeExt) builder).universalcraft$setClientFactory(factory);
        return builder;
    }
}