package net.neoforged.fml.javafmlmod;

import dev.universalcraft.neo.NeoEventBus;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforgespi.language.IModInfo;

public class FMLModContainer extends ModContainer {
    private final IEventBus bus = new NeoEventBus(true);

    /** Not part of NeoForge. */
    public FMLModContainer(IModInfo info) {
        super(info);
        bus.start();
    }

    @Override
    public IEventBus getEventBus() {
        return bus;
    }
}
