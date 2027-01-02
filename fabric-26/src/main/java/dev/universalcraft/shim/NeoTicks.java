package dev.universalcraft.shim;

import dev.universalcraft.neo.NeoMods;
import net.neoforged.bus.api.Event;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Constructor;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** NeoForge's tick and frame events whose classes come with the carried NeoForge library, so they are made by name. */
public final class NeoTicks {
    private static final Map<String, Optional<Constructor<?>>> TYPES = new HashMap<>();

    private NeoTicks() {}

    /** Posts {@code net.neoforged.neoforge.event.<name>}, whose one constructor takes {@code arg}. */
    public static void post(String name, Object arg) {
        if (NeoMods.converted().isEmpty()) return;
        Optional<Constructor<?>> type;
        synchronized (TYPES) { // ticked by the server and the client threads
            type = TYPES.computeIfAbsent(name, NeoTicks::find);
        }
        if (type.isEmpty()) return;
        try {
            NeoForge.EVENT_BUS.post((Event) type.get().newInstance(arg));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            synchronized (TYPES) {
                TYPES.put(name, Optional.empty());
            }
            LoggerFactory.getLogger("UniversalCraft").error("UniversalCraft: a mod's listener for {} failed; it is not sent again", name, e);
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