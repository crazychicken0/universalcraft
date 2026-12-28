package dev.universalcraft.legacy.forge.fml.common.gameevent;

import dev.universalcraft.legacy.forge.fml.common.eventhandler.Event;

public class TickEvent extends Event {
    public enum Phase {
        START, END
    }

    public Phase phase;

    public static class ClientTickEvent extends TickEvent {
    }
}
