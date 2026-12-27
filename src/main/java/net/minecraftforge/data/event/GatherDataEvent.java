package net.minecraftforge.data.event;

import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

/**
 * Forge posts this only when a developer generates a mod's data files, never in a game, and neither does this layer.
 * It exists so that mods can still register listeners for it. UniversalCraft replaces the code those listeners run
 * with code that throws, and checks nothing they reach, so this class needs none of Forge's methods.
 */
public final class GatherDataEvent extends Event implements IModBusEvent {
    private GatherDataEvent() {
        throw new UnsupportedOperationException("data generation does not run in a game");
    }
}
