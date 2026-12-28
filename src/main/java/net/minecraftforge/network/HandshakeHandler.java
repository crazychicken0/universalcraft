package net.minecraftforge.network;

import java.util.function.BiConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/** Forge's login handshake. Login messages are not exchanged on this version; mods name these while registering them. */
public class HandshakeHandler {
    @FunctionalInterface
    public interface HandshakeConsumer<MSG extends IntSupplier> {
        void accept(HandshakeHandler handler, MSG message, Supplier<NetworkEvent.Context> context);
    }

    public static <MSG extends IntSupplier> BiConsumer<MSG, Supplier<NetworkEvent.Context>> biConsumerFor(HandshakeConsumer<MSG> consumer) {
        HandshakeHandler handler = new HandshakeHandler();
        return (message, context) -> consumer.accept(handler, message, context);
    }

    public static <MSG extends IntSupplier> BiConsumer<MSG, Supplier<NetworkEvent.Context>> indexFirst(HandshakeConsumer<MSG> consumer) {
        return biConsumerFor(consumer);
    }
}