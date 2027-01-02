package dev.universalcraft.neo;

import net.neoforged.bus.api.Event;
import net.neoforged.neoforge.common.NeoForge;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * NeoForge 1.21.1's data events, for mods made for it: AddReloadListenerEvent, where a mod adds the readers of its own
 * data files, and OnDatapackSyncEvent, where it sends what it read to a joining player. Their classes are carried from
 * the NeoForge jar only when a mod uses them, so they are made by name.
 */
public final class NeoDataEvents {
    private static final String RELOAD = "net.neoforged.neoforge.event.AddReloadListenerEvent";
    private static final String SYNC = "net.neoforged.neoforge.event.OnDatapackSyncEvent";

    private NeoDataEvents() { }

    private static final java.util.Map<Object, Object> REGISTRIES = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /** The registries a data load ran with, which NeoForge let mods ask the loaded resources for. */
    public static Object registries(Object resources) {
        return REGISTRIES.get(resources);
    }

    /** The listeners mods add to this data load, without NeoForge's wrapper, which has the old reload method. */
    public static List<Object> reloadListeners(Object resources, Object registries) {
        List<Object> out = new ArrayList<>();
        REGISTRIES.put(resources, registries);
        Event event = post(RELOAD, resources, registries);
        if (event == null) return out;
        try {
            for (Object listener : (List<?>) event.getClass().getMethod("getListeners").invoke(event)) {
                if (listener.getClass().getName().startsWith(RELOAD + "$")) {
                    Field wrapped = listener.getClass().getDeclaredField("wrapped");
                    wrapped.setAccessible(true);
                    listener = wrapped.get(listener);
                }
                // A mod's reader that fails must not fail the whole load, which would keep the world from opening.
                out.add(dev.universalcraft.forge.S35GuardedListener.of((net.minecraft.server.packs.resources.PreparableReloadListener) listener));
            }
        } catch (ReflectiveOperationException e) {
            System.err.println("UniversalCraft: could not read the mods' data listeners: " + e);
        }
        System.out.println("UniversalCraft: " + out.size() + " NeoForge data listener(s) added");
        return out;
    }

    public static void datapackSync(Object playerList, Object player) {
        post(SYNC, playerList, player);
    }

    /** RegisterClientReloadListenersEvent, on each mod's own bus: where a mod adds the readers of its assets. */
    public static void clientReloadListeners(Object resourceManager) {
        String name = "net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent";
        try {
            Class<?> type = Class.forName(name, true, NeoDataEvents.class.getClassLoader());
            var constructor = type.getConstructors()[0];
            NeoMods.post(mod -> {
                try {
                    return (Event & net.neoforged.fml.event.IModBusEvent) constructor.newInstance(resourceManager);
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            });
        } catch (ClassNotFoundException absent) {
            // No installed mod uses it.
        } catch (RuntimeException | LinkageError e) {
            System.err.println("UniversalCraft: could not fire " + name + ": " + e);
        }
    }

    private static Event post(String name, Object... args) {
        try {
            Class<?> type = Class.forName(name, true, NeoDataEvents.class.getClassLoader());
            for (var constructor : type.getConstructors()) {
                if (constructor.getParameterCount() != args.length) continue;
                Event event = (Event) constructor.newInstance(args);
                NeoForge.EVENT_BUS.post(event);
                return event;
            }
        } catch (ClassNotFoundException absent) {
            // No installed mod uses it.
        } catch (ReflectiveOperationException | LinkageError e) {
            System.err.println("UniversalCraft: could not fire " + name + ": " + e);
        }
        return null;
    }
}
