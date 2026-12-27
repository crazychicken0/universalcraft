package net.minecraftforge.fml;

import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;

/** Messages between mods, sent during InterModEnqueueEvent and read during InterModProcessEvent. */
public class InterModComms {
    public record IMCMessage(String senderModId, String modId, String method, Supplier<?> messageSupplier) {
        public String getSenderModId() {
            return senderModId;
        }

        public String getModId() {
            return modId;
        }

        public String getMethod() {
            return method;
        }

        @SuppressWarnings("unchecked")
        public <T> Supplier<T> getMessageSupplier() {
            return (Supplier<T>) messageSupplier;
        }
    }

    private static final Map<String, Queue<IMCMessage>> MESSAGES = new ConcurrentHashMap<>();

    public static boolean sendTo(String modId, String method, Supplier<?> thing) {
        return sendTo(ModLoadingContext.get().getActiveContainer().getModId(), modId, method, thing);
    }

    public static boolean sendTo(String senderModId, String modId, String method, Supplier<?> thing) {
        if (!ModList.get().isLoaded(modId)) return false;
        MESSAGES.computeIfAbsent(modId, k -> new ConcurrentLinkedQueue<>()).add(new IMCMessage(senderModId, modId, method, thing));
        return true;
    }

    /** Messages are removed as they are read. */
    public static Stream<IMCMessage> getMessages(String modId, Predicate<String> methodMatcher) {
        Queue<IMCMessage> queue = MESSAGES.get(modId);
        if (queue == null) return Stream.empty();
        return queue.stream().filter(m -> methodMatcher.test(m.method()) && queue.remove(m)).toList().stream();
    }

    public static Stream<IMCMessage> getMessages(String modId) {
        return getMessages(modId, s -> true);
    }
}
