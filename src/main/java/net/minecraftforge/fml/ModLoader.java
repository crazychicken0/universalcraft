package net.minecraftforge.fml;

import dev.universalcraft.forge.ForgeMods;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

import java.util.function.Function;

public class ModLoader {
    private static final ModLoader INSTANCE = new ModLoader();

    public static ModLoader get() {
        return INSTANCE;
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
