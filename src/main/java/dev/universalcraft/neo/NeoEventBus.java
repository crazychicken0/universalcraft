package dev.universalcraft.neo;

import dev.universalcraft.forge.TypedListener;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.event.IModBusEvent;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * NeoForge's event bus: listeners run by priority, then in the order they were added, and cancelled events skip
 * listeners that did not ask for them. The list is copied on write because the client and server threads share a bus.
 */
public final class NeoEventBus implements IEventBus {
    private record Listener(Object owner, Class<?> type, EventPriority priority, boolean receiveCanceled, Consumer<Event> action) { }

    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("UniversalCraft/NeoForge");
    private static final java.util.Set<String> FAILED = ConcurrentHashMap.newKeySet();

    private final List<Listener> listeners = new CopyOnWriteArrayList<>();
    private final Map<Class<?>, Listener[]> byEvent = new ConcurrentHashMap<>();
    private final boolean mod;
    private volatile boolean running;

    /** @param mod whether this is a mod's own bus, which only carries {@link IModBusEvent}s, or the game's, which never does */
    public NeoEventBus(boolean mod) {
        this.mod = mod;
    }

    private void add(Object owner, Class<?> type, EventPriority priority, boolean receiveCanceled, Consumer<Event> action) {
        if (type != Event.class && !UnknownBusEvent.class.isAssignableFrom(type)
                && mod != IModBusEvent.class.isAssignableFrom(type)) {
            throw new IllegalArgumentException("Listener for " + type + " is on the wrong bus: this one is for " + (mod ? "mod" : "game") + " events");
        }
        listeners.add(new Listener(owner, type, priority, receiveCanceled, action));
        byEvent.clear();
    }

    private static List<Method> subscribed(Class<?> type) {
        return Arrays.stream(type.getDeclaredMethods()).filter(m -> m.isAnnotationPresent(SubscribeEvent.class)).toList();
    }

    @Override
    public void register(Object target) {
        boolean statics = target instanceof Class<?>;
        Class<?> type = statics ? (Class<?>) target : target.getClass();
        if (listeners.stream().anyMatch(l -> l.owner == target)) return;
        for (Class<?> c = type.getSuperclass(); c != null; c = c.getSuperclass()) {
            if (!statics && !subscribed(c).isEmpty()) throw new IllegalArgumentException("Attempting to register " + type + ", whose parent " + c + " has @SubscribeEvent methods");
        }
        List<Method> methods = subscribed(type);
        if (methods.isEmpty()) throw new IllegalArgumentException(type + " has no @SubscribeEvent methods, but register was called anyway.");
        for (Method m : methods) {
            if (Modifier.isStatic(m.getModifiers()) != statics) {
                throw new IllegalArgumentException("Expected @SubscribeEvent method " + m + (statics ? " to be static" : " to NOT be static"));
            }
            add(target, m);
        }
    }

    private void add(Object target, Method m) {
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
        MethodHandle bound = target instanceof Class<?> ? handle : handle.bindTo(target);
        SubscribeEvent sub = m.getAnnotation(SubscribeEvent.class);
        add(target, m.getParameterTypes()[0], sub.priority(), sub.receiveCanceled(), event -> {
            try {
                bound.invoke(event);
            } catch (RuntimeException | Error e) {
                throw e;
            } catch (Throwable e) {
                throw new RuntimeException(e);
            }
        });
    }

    /** Registers an @EventBusSubscriber class, putting each method on the bus that carries its event. */
    static void subscribe(Class<?> type, IEventBus modBus, IEventBus gameBus) {
        for (Method m : subscribed(type)) {
            if (!Modifier.isStatic(m.getModifiers())) throw new IllegalArgumentException("@SubscribeEvent method of an @EventBusSubscriber class must be static: " + m);
            boolean forMod = m.getParameterCount() == 1 && IModBusEvent.class.isAssignableFrom(m.getParameterTypes()[0]);
            ((NeoEventBus) (forMod ? modBus : gameBus)).add(type, m);
        }
    }

    @SuppressWarnings("unchecked")
    private void listen(EventPriority priority, boolean receiveCanceled, Class<?> type, Consumer<?> consumer) {
        Object owner = consumer instanceof TypedListener<?> t ? t.action() : consumer;
        add(owner, type, priority, receiveCanceled, (Consumer<Event>) consumer);
    }

    /** The converter attaches the event type to lambda listeners, so only explicit Consumer classes need looking at. */
    private static Class<?> eventType(Consumer<?> consumer) {
        if (consumer instanceof TypedListener<?> t) return t.type();
        for (Method m : consumer.getClass().getMethods()) {
            if (m.getName().equals("accept") && !m.isBridge() && m.getParameterCount() == 1
                    && Event.class.isAssignableFrom(m.getParameterTypes()[0])) return m.getParameterTypes()[0];
        }
        throw new IllegalArgumentException("Cannot tell which event " + consumer.getClass() + " listens for");
    }

    @Override
    public <T extends Event> void addListener(Consumer<T> consumer) {
        listen(EventPriority.NORMAL, false, eventType(consumer), consumer);
    }

    @Override
    public <T extends Event> void addListener(Class<T> eventType, Consumer<T> consumer) {
        listen(EventPriority.NORMAL, false, eventType, consumer);
    }

    @Override
    public <T extends Event> void addListener(EventPriority priority, Consumer<T> consumer) {
        listen(priority, false, eventType(consumer), consumer);
    }

    @Override
    public <T extends Event> void addListener(EventPriority priority, Class<T> eventType, Consumer<T> consumer) {
        listen(priority, false, eventType, consumer);
    }

    @Override
    public <T extends Event> void addListener(EventPriority priority, boolean receiveCanceled, Consumer<T> consumer) {
        listen(priority, receiveCanceled, eventType(consumer), consumer);
    }

    @Override
    public <T extends Event> void addListener(EventPriority priority, boolean receiveCanceled, Class<T> eventType, Consumer<T> consumer) {
        listen(priority, receiveCanceled, eventType, consumer);
    }

    @Override
    public <T extends Event> void addListener(boolean receiveCanceled, Consumer<T> consumer) {
        listen(EventPriority.NORMAL, receiveCanceled, eventType(consumer), consumer);
    }

    @Override
    public <T extends Event> void addListener(boolean receiveCanceled, Class<T> eventType, Consumer<T> consumer) {
        listen(EventPriority.NORMAL, receiveCanceled, eventType, consumer);
    }

    @Override
    public void unregister(Object object) {
        listeners.removeIf(l -> l.owner == object);
        byEvent.clear();
    }

    /** Whether anyone would hear this event; for events that are costly to make. */
    public boolean hears(Class<?> event) {
        return running && listeners(event).length > 0;
    }

    private Listener[] listeners(Class<?> event) {
        Listener[] found = byEvent.get(event);
        if (found == null) {
            found = listeners.stream().filter(l -> l.type.isAssignableFrom(event)).sorted(Comparator.comparing(Listener::priority)).toArray(Listener[]::new);
            byEvent.put(event, found);
        }
        return found;
    }

    private <T extends Event> T post(T event, EventPriority phase) {
        if (!running) return event;
        if (mod != event instanceof IModBusEvent) throw new IllegalArgumentException("Cannot post " + event.getClass() + " to this bus");
        for (Listener l : listeners(event.getClass())) {
            if (phase != null && l.priority != phase) continue;
            if (!l.receiveCanceled && event instanceof ICancellableEvent c && c.isCanceled()) continue;
            try {
                NeoMods.withWorldDataOwner(l, () -> l.action.accept(event));
            } catch (RuntimeException | Error e) {
                if (event instanceof FMLCommonSetupEvent && worldDataUnavailable(e)) {
                    var mod = ModLoadingContext.get().current();
                    if (NeoMods.deferWorldData(mod, l, () -> l.action.accept(event))) continue;
                }
                if (!mod && e instanceof LinkageError) {
                    // The mod asks for something UniversalCraft lacks: its listener does nothing, but the world goes on.
                    if (FAILED.add(event.getClass().getName() + " " + e.getMessage())) LOG.error("A NeoForge mod's listener for {} cannot run", event.getClass().getName(), e);
                    continue;
                }
                String name = event.getClass().getName();
                boolean client = name.startsWith("net.neoforged.neoforge.client.") || name.endsWith(".FMLClientSetupEvent") || name.endsWith(".FMLLoadCompleteEvent");
                if (!dev.universalcraft.forge.StartFailures.deep() && !(dev.universalcraft.forge.StartFailures.skipping() && client)) throw e;
                dev.universalcraft.forge.StartFailures.report("a NeoForge mod", "a listener for " + name, e);
            }
        }
        return event;
    }

    private static boolean worldDataUnavailable(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            String message = cause.getMessage();
            if (message != null && (message.equals("Tags not bound")
                    || message.startsWith("Enchantments are only known while a world is loaded"))) return true;
        }
        return false;
    }

    @Override
    public <T extends Event> T post(T event) {
        return post(event, null);
    }

    @Override
    public <T extends Event> T post(EventPriority phase, T event) {
        return post(event, phase);
    }

    @Override
    public void start() {
        running = true;
    }
}
