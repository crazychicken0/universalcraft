package dev.universalcraft.forge;

import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.GenericEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.IGenericEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Forge's event bus: listeners run by priority, then in the order they were added, and cancelled events skip
 * listeners that did not ask for them. The list is copied on write because the client and server threads share a bus.
 */
public final class ForgeEventBus implements IEventBus {
    private record Listener(Object owner, Class<?> type, Type filter, EventPriority priority, boolean receiveCanceled, Consumer<Event> action) {
        boolean wants(Event e) {
            return type.isInstance(e) && (filter == null || e instanceof IGenericEvent<?> g && g.getGenericType() == filter)
                    && (receiveCanceled || !e.isCanceled());
        }
    }

    private final List<Listener> listeners = new CopyOnWriteArrayList<>();
    private final Class<?> marker;
    private volatile boolean running;
    private final java.util.Map<Class<?>, Boolean> heard = new java.util.concurrent.ConcurrentHashMap<>();

    /** @param marker the interface every event on this bus must have, or null */
    public ForgeEventBus(Class<?> marker, boolean running) {
        this.marker = marker;
        this.running = running;
    }

    private void add(Object owner, Class<?> type, Type filter, EventPriority priority, boolean receiveCanceled, Consumer<Event> action) {
        if (marker != null && type != Event.class && !marker.isAssignableFrom(type)) {
            throw new IllegalArgumentException("Listener for event " + type + " takes an argument that is not a subtype of " + marker);
        }
        listeners.add(new Listener(owner, type, filter, priority, receiveCanceled, action));
        heard.clear();
    }

    @Override
    public void register(Object target) {
        boolean statics = target instanceof Class<?>;
        Class<?> type = statics ? (Class<?>) target : target.getClass();
        if (listeners.stream().anyMatch(l -> l.owner == target)) return;
        for (Method m : candidates(type)) {
            SubscribeEvent sub = subscription(type, m);
            if (sub == null || Modifier.isStatic(m.getModifiers()) != statics) continue;
            if (m.getParameterCount() != 1 || !Event.class.isAssignableFrom(m.getParameterTypes()[0])) {
                throw new IllegalArgumentException("@SubscribeEvent method must take one event: " + m);
            }
            MethodHandle handle;
            try {
                m.setAccessible(true);
                handle = MethodHandles.lookup().unreflect(m);
            } catch (IllegalAccessException e) {
                throw new IllegalArgumentException("Cannot access " + m, e);
            }
            MethodHandle bound = statics ? handle : handle.bindTo(target);
            Type filter = m.getGenericParameterTypes()[0] instanceof ParameterizedType p && GenericEvent.class.isAssignableFrom(m.getParameterTypes()[0])
                    ? erase(p.getActualTypeArguments()[0]) : null;
            add(target, m.getParameterTypes()[0], filter, sub.priority(), sub.receiveCanceled(), event -> {
                try {
                    bound.invoke(event);
                } catch (RuntimeException | Error e) {
                    throw e;
                } catch (Throwable e) {
                    throw new RuntimeException(e);
                }
            });
        }
    }

    /**
     * The public methods, and the other annotated ones declared along the way: Forge's class transformer makes every
     * {@code @SubscribeEvent} method public, so mods declare them package-private or private.
     */
    private static java.util.Collection<Method> candidates(Class<?> type) {
        java.util.Map<String, Method> found = new java.util.LinkedHashMap<>();
        for (Method m : type.getMethods()) found.putIfAbsent(signature(m), m);
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            for (Method m : c.getDeclaredMethods()) {
                if (!Modifier.isPublic(m.getModifiers()) && m.isAnnotationPresent(SubscribeEvent.class)) found.putIfAbsent(signature(m), m);
            }
        }
        return found.values();
    }

    private static String signature(Method m) {
        return m.getName() + java.util.Arrays.toString(m.getParameterTypes());
    }

    /** As in Forge, an override without the annotation still counts when the method it overrides has it. */
    private static SubscribeEvent subscription(Class<?> type, Method m) {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            try {
                SubscribeEvent sub = c.getDeclaredMethod(m.getName(), m.getParameterTypes()).getAnnotation(SubscribeEvent.class);
                if (sub != null) return sub;
            } catch (NoSuchMethodException e) {
                // declared further up
            }
        }
        return null;
    }

    private static Type erase(Type t) {
        return t instanceof ParameterizedType p ? p.getRawType() : t instanceof Class<?> c ? c : null;
    }

    private static Class<?> eventType(Consumer<?> consumer) {
        if (consumer instanceof TypedListener<?> t) return t.type();
        for (Method m : consumer.getClass().getMethods()) {
            if (m.getName().equals("accept") && !m.isBridge() && m.getParameterCount() == 1
                    && Event.class.isAssignableFrom(m.getParameterTypes()[0])) return m.getParameterTypes()[0];
        }
        throw new IllegalArgumentException("Cannot tell which event " + consumer.getClass() + " listens for");
    }

    @SuppressWarnings("unchecked")
    private void listen(Type filter, EventPriority priority, boolean receiveCanceled, Class<?> type, Consumer<?> consumer) {
        Object owner = consumer instanceof TypedListener<?> t ? t.action() : consumer;
        add(owner, type, filter, priority, receiveCanceled, (Consumer<Event>) consumer);
    }

    @Override
    public <T extends Event> void addListener(Consumer<T> consumer) {
        addListener(EventPriority.NORMAL, consumer);
    }

    @Override
    public <T extends Event> void addListener(EventPriority priority, Consumer<T> consumer) {
        addListener(priority, false, consumer);
    }

    @Override
    public <T extends Event> void addListener(EventPriority priority, boolean receiveCanceled, Consumer<T> consumer) {
        listen(null, priority, receiveCanceled, eventType(consumer), consumer);
    }

    @Override
    public <T extends Event> void addListener(EventPriority priority, boolean receiveCanceled, Class<T> eventType, Consumer<T> consumer) {
        listen(null, priority, receiveCanceled, eventType, consumer);
    }

    @Override
    public <T extends GenericEvent<? extends F>, F> void addGenericListener(Class<F> filter, Consumer<T> consumer) {
        addGenericListener(filter, EventPriority.NORMAL, consumer);
    }

    @Override
    public <T extends GenericEvent<? extends F>, F> void addGenericListener(Class<F> filter, EventPriority priority, Consumer<T> consumer) {
        addGenericListener(filter, priority, false, consumer);
    }

    @Override
    public <T extends GenericEvent<? extends F>, F> void addGenericListener(Class<F> filter, EventPriority priority, boolean receiveCanceled, Consumer<T> consumer) {
        listen(filter, priority, receiveCanceled, eventType(consumer), consumer);
    }

    @Override
    public <T extends GenericEvent<? extends F>, F> void addGenericListener(Class<F> filter, EventPriority priority, boolean receiveCanceled, Class<T> eventType, Consumer<T> consumer) {
        listen(filter, priority, receiveCanceled, eventType, consumer);
    }

    @Override
    public void unregister(Object object) {
        listeners.removeIf(l -> l.owner == object);
        heard.clear();
    }

    /** Whether posting an event of this type would reach anyone, so that it need not be made otherwise. */
    public boolean hears(Class<? extends Event> type) {
        return running && heard.computeIfAbsent(type, t -> listeners.stream().anyMatch(l -> l.type.isAssignableFrom(t)));
    }

    @Override
    public boolean post(Event event) {
        if (!running) return false;
        if (marker != null && !marker.isInstance(event)) {
            throw new IllegalArgumentException("Cannot post " + event.getClass() + " to this bus: it is not a " + marker);
        }
        for (EventPriority p : EventPriority.values()) {
            for (Listener l : listeners) {
                if (l.priority != p || !l.wants(event)) continue;
                event.setPhase(p);
                try {
                    l.action.accept(event);
                } catch (RuntimeException | Error e) {
                    if (event instanceof FMLCommonSetupEvent && worldDataUnavailable(e)) {
                        ModContainer mod = ModLoadingContext.get().getActiveContainer();
                        ForgeMods.deferWorldData(mod, () -> l.action.accept(event));
                        continue;
                    }
                    if (!StartFailures.deep() && !(StartFailures.skipping() && clientStep(event))) throw e;
                    StartFailures.report(net.minecraftforge.fml.ModLoadingContext.get().getActiveNamespace(), "a listener for " + event.getClass().getName(), e);
                }
            }
        }
        return event.isCanceled();
    }

    private static boolean worldDataUnavailable(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            String message = cause.getMessage();
            if (message != null && (message.equals("Tags not bound")
                    || message.startsWith("Enchantments are only known while a world is loaded"))) return true;
        }
        return false;
    }

    /** Client set-up and display events: a mod works without one of its listeners, unlike without its registrations. */
    private static boolean clientStep(Event event) {
        String name = event.getClass().getName();
        return name.startsWith("net.minecraftforge.client.") || name.endsWith(".FMLClientSetupEvent") || name.endsWith(".FMLLoadCompleteEvent");
    }

    @Override
    public void shutdown() {
        running = false;
    }

    @Override
    public void start() {
        running = true;
    }
}
