package net.minecraftforge.eventbus.api;

import java.util.function.Consumer;

public interface IEventBus {
    void register(Object target);

    <T extends Event> void addListener(Consumer<T> consumer);

    <T extends Event> void addListener(EventPriority priority, Consumer<T> consumer);

    <T extends Event> void addListener(EventPriority priority, boolean receiveCanceled, Consumer<T> consumer);

    <T extends Event> void addListener(EventPriority priority, boolean receiveCanceled, Class<T> eventType, Consumer<T> consumer);

    <T extends GenericEvent<? extends F>, F> void addGenericListener(Class<F> filter, Consumer<T> consumer);

    <T extends GenericEvent<? extends F>, F> void addGenericListener(Class<F> filter, EventPriority priority, Consumer<T> consumer);

    <T extends GenericEvent<? extends F>, F> void addGenericListener(Class<F> filter, EventPriority priority, boolean receiveCanceled, Consumer<T> consumer);

    <T extends GenericEvent<? extends F>, F> void addGenericListener(Class<F> filter, EventPriority priority, boolean receiveCanceled, Class<T> eventType, Consumer<T> consumer);

    void unregister(Object object);

    /** @return whether the event was cancelled */
    boolean post(Event event);

    default <T extends Event> T fire(T event) {
        post(event);
        return event;
    }

    void shutdown();

    void start();
}
