package dev.universalcraft.legacy.forge.event.world;

import dev.universalcraft.legacy.forge.fml.common.eventhandler.Event;
import net.minecraft.world.level.Level;

public class WorldEvent extends Event {
    public Level getWorld() {
        return null;
    }

    public static class Load extends WorldEvent {
    }

    public static class Unload extends WorldEvent {
    }
}
