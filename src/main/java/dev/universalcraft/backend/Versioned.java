package dev.universalcraft.backend;

import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.minecraft.server.level.ServerLevel;

/** What {@link Interactions} needs that differs between game versions. 26.4 has its own copy. */
final class Versioned {
    private Versioned() {
    }

    /** Whether a click on an entity asks twice, once with the point and once without. */
    static boolean separateEntityClicks() {
        return true;
    }

    /** Hears each server world as it loads (true) and as it closes (false). */
    static void levels(BiConsumer<ServerLevel, Boolean> heard) {
        ServerWorldEvents.LOAD.register((server, level) -> heard.accept(level, true));
        ServerWorldEvents.UNLOAD.register((server, level) -> heard.accept(level, false));
    }
}
