package dev.universalcraft.shim;

import dev.universalcraft.neo.NeoMods;
import net.neoforged.bus.api.Event;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Constructor;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** NeoForge's tick, frame and input events whose classes come with the carried NeoForge library, so they are made by name. */
public final class NeoTicks {
    private static final Map<String, Optional<Constructor<?>>> TYPES = new HashMap<>();

    private NeoTicks() {}

    /** Posts {@code net.neoforged.neoforge.<name>}, made by its one constructor; the event, or null if there is none. */
    public static Event post(String name, Object... args) {
        if (NeoMods.converted().isEmpty()) return null;
        Optional<Constructor<?>> type;
        synchronized (TYPES) { // ticked by the server and the client threads
            type = TYPES.computeIfAbsent(name, NeoTicks::find);
        }
        if (type.isEmpty()) return null;
        try {
            Event event = (Event) type.get().newInstance(args);
            NeoForge.EVENT_BUS.post(event);
            return event;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            synchronized (TYPES) {
                TYPES.put(name, Optional.empty());
            }
            LoggerFactory.getLogger("UniversalCraft").error("UniversalCraft: a mod's listener for {} failed; it is not sent again", name, e);
            return null;
        }
    }

    private static Optional<Constructor<?>> find(String name) {
        try {
            return Optional.of(Class.forName("net.neoforged.neoforge." + name, false, NeoTicks.class.getClassLoader()).getConstructors()[0]);
        } catch (ClassNotFoundException absent) {
            return Optional.empty();
        }
    }
}