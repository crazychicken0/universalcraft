package net.minecraftforge.common;

import dev.universalcraft.forge.ForgeEventBus;
import net.minecraftforge.eventbus.api.IEventBus;

public class MinecraftForge {
    /** Starts once loading is complete. As in Forge, events posted before that are dropped. */
    public static final IEventBus EVENT_BUS = new ForgeEventBus(null, false);
}
