package net.minecraftforge.fml.javafmlmod;

import dev.universalcraft.forge.ForgeEventBus;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.event.IModBusEvent;
import net.minecraftforge.forgespi.language.IModInfo;

public class FMLModContainer extends ModContainer {
    private final IEventBus eventBus = new ForgeEventBus(IModBusEvent.class, true);
    private final FMLJavaModLoadingContext context = new FMLJavaModLoadingContext(this);
    private Object mod;

    public FMLModContainer(IModInfo info) {
        super(info);
    }

    public IEventBus getEventBus() {
        return eventBus;
    }

    /** Not part of Forge: used by the bootstrap. */
    public FMLJavaModLoadingContext context() {
        return context;
    }

    /** Not part of Forge: used by the bootstrap. */
    public void setMod(Object instance) {
        mod = instance;
    }

    @Override
    public boolean matches(Object other) {
        return other == mod;
    }

    @Override
    public Object getMod() {
        return mod;
    }
}
