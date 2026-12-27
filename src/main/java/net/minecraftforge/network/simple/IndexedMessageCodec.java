package net.minecraftforge.network.simple;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;

import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

/** Holds what a channel knows about each kind of message. */
public class IndexedMessageCodec {
    private IndexedMessageCodec() { }

    public static class MessageHandler<MSG> {
        final int index;
        final Class<MSG> type;
        final BiConsumer<MSG, FriendlyByteBuf> encoder;
        final Function<FriendlyByteBuf, MSG> decoder;
        final BiConsumer<MSG, Supplier<NetworkEvent.Context>> consumer;
        final Optional<NetworkDirection> direction;

        public MessageHandler(int index, Class<MSG> type, BiConsumer<MSG, FriendlyByteBuf> encoder, Function<FriendlyByteBuf, MSG> decoder,
                              BiConsumer<MSG, Supplier<NetworkEvent.Context>> consumer, Optional<NetworkDirection> direction) {
            if (index < 0 || index > 255) throw new IllegalArgumentException("Message index " + index + " does not fit in a byte");
            this.index = index;
            this.type = type;
            this.encoder = encoder;
            this.decoder = decoder;
            this.consumer = consumer;
            this.direction = direction;
        }
    }
}
