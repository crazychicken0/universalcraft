package dev.universalcraft.api;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Where backends post universal events and frontends listen. A listener says whether anyone behind it is listening, so
 * that a backend can skip making an event at all.
 */
public final class UEvents {
    private record Listener(BooleanSupplier active, Consumer<UEvent> action) { }

    private static final Map<Class<?>, List<Listener>> LISTENERS = new ConcurrentHashMap<>();
    private static volatile UHost host;

    private UEvents() { }

    /** Adds a listener that only counts while {@code active} says someone is behind it. */
    @SuppressWarnings("unchecked")
    public static <E extends UEvent> void listen(Class<E> type, BooleanSupplier active, Consumer<E> action) {
        LISTENERS.computeIfAbsent(type, k -> new CopyOnWriteArrayList<>()).add(new Listener(active, (Consumer<UEvent>) action));
    }

    /**
     * Adds a listener that always listens. Block break and block place events fire on the server side only. An
     * exception thrown by a listener is not caught.
     */
    public static <E extends UEvent> void listen(Class<E> type, Consumer<E> action) {
        listen(type, () -> true, action);
    }

    /** Whether any listener of this event is active. */
    public static boolean heard(Class<? extends UEvent> type) {
        List<Listener> list = LISTENERS.get(type);
        if (list == null) return false;
        for (Listener l : list) {
            if (l.active.getAsBoolean()) return true;
        }
        return false;
    }

    /** Runs the active listeners and returns the event, now carrying the result. */
    public static <E extends UEvent> E post(E event) {
        List<Listener> list = LISTENERS.get(event.getClass());
        if (list != null) {
            for (Listener l : list) {
                if (l.active.getAsBoolean()) l.action.accept(event);
            }
        }
        return event;
    }

    /** The running game's side of the API. */
    public static UHost host() {
        UHost h = host;
        if (h == null) throw new IllegalStateException("no UniversalCraft backend is set up");
        return h;
    }

    /** Sets the backend; UniversalCraft does this at start. */
    public static void host(UHost newHost) {
        host = newHost;
    }
}