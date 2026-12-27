package dev.universalcraft.neo;

import net.neoforged.bus.api.Event;
import net.neoforged.neoforge.common.NeoForge;

import java.util.function.Supplier;

/** Where the game's code, through mixins, posts NeoForge's events. */
public final class NeoHooks {
    private NeoHooks() {
    }

    /** Posts an event on the game's bus if anyone listens for its type, without making it otherwise. */
    public static <T extends Event> void post(Class<T> type, Supplier<T> event) {
        NeoEventBus bus = (NeoEventBus) NeoForge.EVENT_BUS;
        if (bus.hears(type)) bus.post(event.get());
    }
}
