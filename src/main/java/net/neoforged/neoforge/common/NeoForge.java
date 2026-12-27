package net.neoforged.neoforge.common;

import dev.universalcraft.neo.NeoEventBus;
import net.neoforged.bus.api.IEventBus;

public class NeoForge {
    public static final IEventBus EVENT_BUS = new NeoEventBus(false);
}
