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

    /** The listeners mods add to this data load, without NeoForge's wrapper, which has the old reload method. */
    public static List<Object> reloadListeners(Object resources, Object registries) {
        List<Object> out = new ArrayList<>();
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
