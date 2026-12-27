package net.neoforged.fml;

import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.event.IModBusEvent;

import java.util.function.Function;

public final class ModLoader {
    public static <T extends Event & IModBusEvent> void postEvent(T event) {
        for (EventPriority p : EventPriority.values()) for (ModContainer mod : ModList.get().getSortedMods()) mod.acceptEvent(p, event);
    }

    public static <T extends Event & IModBusEvent> T postEventWithReturn(T event) {
        postEvent(event);
        return event;
    }

    public static <T extends Event & IModBusEvent> void runEventGenerator(Function<ModContainer, T> generator) {
        for (ModContainer mod : ModList.get().getSortedMods()) mod.acceptEvent(generator.apply(mod));
    }

    public static <T extends Event & IModBusEvent> void postEventWrapContainerInModOrder(T event) {
        for (ModContainer mod : ModList.get().getSortedMods()) mod.acceptEvent(event);
    }

    /** A converted mod that fails to load stops the game at once, so this is never asked while there are errors. */
    public static boolean hasErrors() {
        return false;
    }
}
