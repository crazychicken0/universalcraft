package dev.universalcraft.backend;

import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.minecraft.server.level.ServerLevel;

/** What {@link Interactions} needs that differs between game versions. This is 26.4's copy. */
final class Versioned {
    private Versioned() {
    }

    /** Whether a click on an entity asks twice; 26.4 asks once, with the point. */
    static boolean separateEntityClicks() {
        return false;
    }

    /** Hears each server world as it loads (true) and as it closes (false). */
    static void levels(BiConsumer<ServerLevel, Boolean> heard) {
        ServerLevelEvents.LOAD.register((server, level) -> heard.accept(level, true));
        ServerLevelEvents.UNLOAD.register((server, level) -> heard.accept(level, false));
    }
}
