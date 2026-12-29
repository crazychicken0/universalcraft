package dev.universalcraft.legacy;

import dev.universalcraft.legacy.forge.fml.common.network.NetworkRegistry;
import dev.universalcraft.legacy.forge.fml.common.network.simpleimpl.IMessage;
import dev.universalcraft.legacy.forge.fml.common.network.simpleimpl.IMessageHandler;
import dev.universalcraft.legacy.forge.fml.common.network.simpleimpl.MessageContext;
import dev.universalcraft.legacy.forge.fml.relauncher.Side;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/** 1.12.2's SimpleNetworkWrapper messages, all in one payload of the game. */
public final class Net {
    public record Message(String channel, int id, byte[] data) implements CustomPacketPayload {
        public static final Type<Message> TYPE = new Type<>(Identifier.fromNamespaceAndPath("universalcraft", "legacy_net"));
        static final StreamCodec<FriendlyByteBuf, Message> CODEC = StreamCodec.of((buf, m) -> {
            buf.writeUtf(m.channel);
            buf.writeVarInt(m.id);
            buf.writeByteArray(m.data);
        }, buf -> new Message(buf.readUtf(), buf.readVarInt(), buf.readByteArray()));

        @Override
        public Type<Message> type() {
            return TYPE;
        }
    }

    private record Kind(Class<?> handler, Class<?> message) {
    }

    /** channel, id and receiving side -> what reads and handles it; and each message class its id. */
    private static final Map<String, Kind> KINDS = new HashMap<>();
    private static final Map<String, Integer> IDS = new HashMap<>();
    /** Set by the client. */
    private static Consumer<Message> server;

    static void start() {
        PayloadTypeRegistry.serverboundPlay().register(Message.TYPE, Message.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Message.TYPE, Message.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Message.TYPE, (payload, context) -> {
            Message reply = receive(payload, Side.SERVER, new MessageContext(Side.SERVER, context.player().connection));
            if (reply != null) ServerPlayNetworking.send(context.player(), reply);
        });
    }

    public static void toServerThrough(Consumer<Message> send) {
        server = send;
    }

    public static void register(String channel, int id, Side side, Class<?> handler, Class<?> message) {
        KINDS.put(channel + ':' + id + ':' + side, new Kind(handler, message));
        IDS.put(channel + ':' + message.getName(), id);
    }

    private static Message write(String channel, IMessage message) {
        Integer id = IDS.get(channel + ':' + message.getClass().getName());
        if (id == null) throw new IllegalStateException("message not registered on " + channel + ": " + message.getClass().getName());
        var buf = Unpooled.buffer();
        message.toBytes(buf);
        return new Message(channel, id, ByteBufUtil.getBytes(buf));
    }

    /** Runs the handler on the thread the game gives payloads to, its main one; returns the reply to send back, or null. */
    @SuppressWarnings("unchecked")
    public static Message receive(Message payload, Side side, MessageContext context) {
        Kind kind = KINDS.get(payload.channel + ':' + payload.id + ':' + side);
        if (kind == null) {
            Legacy.unsupported("a message nothing registered: " + payload.channel + " " + payload.id);
            return null;
        }
        try {
            IMessage message = (IMessage) instance(kind.message);
            message.fromBytes(Unpooled.wrappedBuffer(payload.data));
            IMessage reply = ((IMessageHandler<IMessage, IMessage>) instance(kind.handler)).onMessage(message, context);
            return reply == null ? null : write(payload.channel, reply);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            Legacy.unsupported("handling " + kind.message.getName() + " (" + e + ")");
            return null;
        }
    }

    private static Object instance(Class<?> type) throws ReflectiveOperationException {
        var constructor = type.getDeclaredConstructor();
        constructor.setAccessible(true);
        return constructor.newInstance();
    }

    public static void toServer(String channel, IMessage message) {
        if (server != null) server.accept(write(channel, message));
    }

    public static void toPlayer(String channel, IMessage message, ServerPlayer player) {
        ServerPlayNetworking.send(player, write(channel, message));
    }

    /** To the players near a point, or to all of them where there is none. */
    public static void around(String channel, IMessage message, NetworkRegistry.TargetPoint point) {
        if (Legacy.server() == null) return;
        Message payload = write(channel, message);
        var dimension = point == null ? null : point.dimension == -1 ? Level.NETHER : point.dimension == 1 ? Level.END : Level.OVERWORLD;
        for (ServerPlayer player : Legacy.server().getPlayerList().getPlayers()) {
            if (point != null && (player.level().dimension() != dimension || player.distanceToSqr(point.x, point.y, point.z) > point.range * point.range)) continue;
            ServerPlayNetworking.send(player, payload);
        }
    }
}