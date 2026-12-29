package net.minecraftforge.network.simple;

import dev.universalcraft.forge.ForgeNetwork;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;
import dev.universalcraft.shim.WorldRegistries;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.apache.commons.lang3.tuple.Pair;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * A Forge message channel carried as one Fabric play payload type named after the channel. Each message is its index
 * byte followed by what the mod's encoder writes, as in Forge. Protocol versions are not compared when players join.
 */
public class SimpleChannel {
    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft");
    private final ResourceLocation name;
    private final Map<Integer, IndexedMessageCodec.MessageHandler<?>> byIndex = new HashMap<>();
    private final Map<Class<?>, IndexedMessageCodec.MessageHandler<?>> byType = new HashMap<>();
    private final ForgeNetwork.Channel carrier;

    public SimpleChannel(ResourceLocation name) {
        this.name = name;
        this.carrier = ForgeNetwork.open(name, this::receive);
    }

    @SuppressWarnings("unchecked")
    public <MSG> int encodeMessage(MSG message, FriendlyByteBuf buf) {
        IndexedMessageCodec.MessageHandler<MSG> handler = (IndexedMessageCodec.MessageHandler<MSG>) byType.get(message.getClass());
        if (handler == null) throw new IllegalArgumentException("Message " + message.getClass().getName() + " is not registered on channel " + name);
        buf.writeByte(handler.index);
        if (handler.encoder != null) handler.encoder.accept(message, buf);
        return handler.index;
    }

    public <MSG> IndexedMessageCodec.MessageHandler<MSG> registerMessage(int index, Class<MSG> type, BiConsumer<MSG, FriendlyByteBuf> encoder,
                                                                       Function<FriendlyByteBuf, MSG> decoder, BiConsumer<MSG, Supplier<NetworkEvent.Context>> consumer) {
        return registerMessage(index, type, encoder, decoder, consumer, Optional.empty());
    }

    public <MSG> IndexedMessageCodec.MessageHandler<MSG> registerMessage(int index, Class<MSG> type, BiConsumer<MSG, FriendlyByteBuf> encoder,
                                                                       Function<FriendlyByteBuf, MSG> decoder, BiConsumer<MSG, Supplier<NetworkEvent.Context>> consumer,
                                                                       Optional<NetworkDirection> direction) {
        IndexedMessageCodec.MessageHandler<MSG> handler = new IndexedMessageCodec.MessageHandler<>(index, type, encoder, decoder, consumer, direction);
        byIndex.put(index, handler);
        byType.put(type, handler);
        return handler;
    }

    private byte[] bytes(Object message) {
        FriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), WorldRegistries.current());
        encodeMessage(message, buf);
        byte[] out = new byte[buf.readableBytes()];
        buf.readBytes(out);
        return out;
    }

    public <MSG> void sendToServer(MSG message) {
        carrier.toServer(bytes(message));
    }

    public <MSG> void sendTo(MSG message, Connection connection, NetworkDirection direction) {
        if (direction == NetworkDirection.PLAY_TO_SERVER) {
            sendToServer(message);
        } else if (direction == NetworkDirection.PLAY_TO_CLIENT && connection.getPacketListener() instanceof ServerGamePacketListenerImpl listener) {
            carrier.toPlayer(listener.player, bytes(message));
        } else {
            throw new UnsupportedOperationException("UniversalCraft: only play messages can be sent, not " + direction);
        }
    }

    public <MSG> void send(PacketDistributor.PacketTarget target, MSG message) {
        if (target.getDirection() == NetworkDirection.PLAY_TO_SERVER) {
            sendToServer(message);
            return;
        }
        byte[] data = bytes(message);
        for (ServerPlayer player : ForgeNetwork.players(target)) carrier.toPlayer(player, data);
    }

    public <MSG> void reply(MSG message, NetworkEvent.Context context) {
        if (context.getSender() != null) carrier.toPlayer(context.getSender(), bytes(message));
        else sendToServer(message);
    }

    public boolean isRemotePresent(Connection connection) {
        if (connection.getPacketListener() instanceof ServerGamePacketListenerImpl listener) return carrier.canSend(listener.player);
        return carrier.canSendToServer();
    }

    public <M> MessageBuilder<M> messageBuilder(Class<M> type, int index) {
        return new MessageBuilder<>(this, type, index, Optional.empty());
    }

    public <M> MessageBuilder<M> messageBuilder(Class<M> type, int index, NetworkDirection direction) {
        return new MessageBuilder<>(this, type, index, Optional.of(direction));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void receive(byte[] data, NetworkDirection direction, ServerPlayer sender, RegistryAccess registries) {
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(data), registries);
        int index = buf.readUnsignedByte();
        IndexedMessageCodec.MessageHandler handler = byIndex.get(index);
        if (handler == null) {
            LOG.warn("Channel {} received unknown message {}; ignored", name, index);
            return;
        }
        if (handler.direction.isPresent() && handler.direction.get() != direction) {
            LOG.warn("Channel {} received message {} going {}, which it only accepts going {}; ignored", name, index, direction, handler.direction.get());
            return;
        }
        Object message = handler.decoder == null ? null : handler.decoder.apply(buf);
        NetworkEvent.Context context = new NetworkEvent.Context(direction, sender);
        if (handler.consumer != null) handler.consumer.accept(message, (Supplier<NetworkEvent.Context>) () -> context);
    }

    public static class MessageBuilder<MSG> {
        private final SimpleChannel channel;
        private final Class<MSG> type;
        private final int index;
        private final Optional<NetworkDirection> direction;
        private BiConsumer<MSG, FriendlyByteBuf> encoder;
        private Function<FriendlyByteBuf, MSG> decoder;
        private BiConsumer<MSG, Supplier<NetworkEvent.Context>> consumer;

        MessageBuilder(SimpleChannel channel, Class<MSG> type, int index, Optional<NetworkDirection> direction) {
            this.channel = channel;
            this.type = type;
            this.index = index;
            this.direction = direction;
        }

        public MessageBuilder<MSG> encoder(BiConsumer<MSG, FriendlyByteBuf> encoder) {
            this.encoder = encoder;
            return this;
        }

        public MessageBuilder<MSG> decoder(Function<FriendlyByteBuf, MSG> decoder) {
            this.decoder = decoder;
            return this;
        }

        /** Play messages never answer by themselves, so there is nothing to switch off. */
        public MessageBuilder<MSG> noResponse() {
            return this;
        }

        public MessageBuilder<MSG> consumerNetworkThread(BiConsumer<MSG, Supplier<NetworkEvent.Context>> consumer) {
            this.consumer = consumer;
            return this;
        }

        /** As Forge: runs the handler as queued work on the game thread and marks the message handled. */
        public MessageBuilder<MSG> consumerMainThread(BiConsumer<MSG, Supplier<NetworkEvent.Context>> consumer) {
            this.consumer = (message, context) -> {
                context.get().enqueueWork(() -> consumer.accept(message, context));
                context.get().setPacketHandled(true);
            };
            return this;
        }

        public MessageBuilder<MSG> loginIndex(Function<MSG, Integer> getter, BiConsumer<MSG, Integer> setter) {
            return this;
        }

        /** There is no login handshake of Forge's kind here, so what a mod sends in one does not arrive; said once. */
        public MessageBuilder<MSG> markAsLoginPacket() {
            LOG.warn("Channel {}: {} is a login message, which is not sent on this version", channel.name, type.getSimpleName());
            return this;
        }

        public MessageBuilder<MSG> buildLoginPacketList(Function<Boolean, List<Pair<String, MSG>>> packets) {
            return markAsLoginPacket();
        }

        public void add() {
            channel.registerMessage(index, type, encoder, decoder, consumer, direction);
        }
    }
}
