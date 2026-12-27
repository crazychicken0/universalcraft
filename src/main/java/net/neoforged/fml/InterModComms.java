package net.neoforged.fml;

import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;

public class InterModComms {
    private static final Map<String, Queue<IMCMessage>> MESSAGES = new ConcurrentHashMap<>();

    public static boolean sendTo(String modId, String method, Supplier<?> thing) {
        return sendTo(ModLoadingContext.get().getActiveContainer().getModId(), modId, method, thing);
    }

    public static boolean sendTo(String senderModId, String modId, String method, Supplier<?> thing) {
        if (!ModList.get().isLoaded(modId)) return false;
        MESSAGES.computeIfAbsent(modId, k -> new ConcurrentLinkedQueue<>()).add(new IMCMessage(senderModId, modId, method, thing));
        return true;
    }

    /** Reading a message takes it, as in NeoForge. */
    public static Stream<IMCMessage> getMessages(String modId, Predicate<String> methodMatcher) {
        Queue<IMCMessage> queue = MESSAGES.get(modId);
        if (queue == null) return Stream.empty();
        List<IMCMessage> out = queue.stream().filter(m -> methodMatcher.test(m.method())).toList();
        queue.removeAll(out);
        return out.stream();
    }

    public static Stream<IMCMessage> getMessages(String modId) {
        return getMessages(modId, s -> true);
    }

    public record IMCMessage(String senderModId, String modId, String method, Supplier<?> messageSupplier) {
        public String getSenderModId() {
            return senderModId;
        }

        public String getMethod() {
            return method;
        }

        @SuppressWarnings("unchecked")
        public <T> Supplier<T> getMessageSupplier() {
            return (Supplier<T>) messageSupplier;
        }
    }
}
