package net.minecraftforge.fml.event.lifecycle;

import net.minecraftforge.fml.ModContainer;

public class InterModEnqueueEvent extends ParallelDispatchEvent {
    public InterModEnqueueEvent(ModContainer container) {
        super(container);
    }
}
