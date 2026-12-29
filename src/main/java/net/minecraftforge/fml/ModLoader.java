package net.minecraftforge.fml;

import dev.universalcraft.forge.ForgeMods;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

import java.util.function.Function;

public class ModLoader {
    private static final ModLoader INSTANCE = new ModLoader();

    private static final java.util.Set<String> COMPLETED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public static ModLoader get() {
        return INSTANCE;
    }

    /** Whether a stage of loading, by Forge's name for it, is over. */
    public boolean hasCompletedState(String name) {
        return COMPLETED.contains(name);
    }

    /** Not part of Forge: used by the bootstrap. */
    public static void completed(String... names) {
        COMPLETED.addAll(java.util.List.of(names));
    }

    /** A converted mod that fails to load stops the game, so anything still running loaded correctly. */
    public static boolean isLoadingStateValid() {
        return true;
    }

    public static boolean isDataGenRunning() {
        return false;
    }

    public <T extends Event & IModBusEvent> void runEventGenerator(Function<ModContainer, T> generator) {
        ForgeMods.post(generator::apply);
    }

    public <T extends Event & IModBusEvent> void postEvent(T event) {
        ForgeMods.post(mod -> event);
    }

    public <T extends Event & IModBusEvent> T postEventWithReturn(T event) {
        postEvent(event);
        return event;
    }
}
