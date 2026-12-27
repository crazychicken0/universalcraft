package net.neoforged.fml.event.lifecycle;

import net.neoforged.fml.ModContainer;

public class FMLConstructModEvent extends ParallelDispatchEvent {
    public FMLConstructModEvent(ModContainer container) {
        super(container);
    }
}
