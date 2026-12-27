package net.minecraftforge.fml.javafmlmod;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;

public class FMLJavaModLoadingContext extends ModLoadingContext {
    private final FMLModContainer container;

    FMLJavaModLoadingContext(FMLModContainer container) {
        this.container = container;
        setActiveContainer(container);
    }

    public IEventBus getModEventBus() {
        return container.getEventBus();
    }

    @Override
    public FMLModContainer getContainer() {
        return container;
    }

    public static FMLJavaModLoadingContext get() {
        if (ModLoadingContext.get().getActiveContainer() instanceof FMLModContainer m) return m.context();
        throw new IllegalStateException("No Forge mod is being loaded on this thread");
    }
}
