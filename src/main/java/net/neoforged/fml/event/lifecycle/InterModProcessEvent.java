package net.neoforged.fml.event.lifecycle;

import net.neoforged.fml.ModContainer;

public class InterModProcessEvent extends ParallelDispatchEvent {
    public InterModProcessEvent(ModContainer container) {
        super(container);
    }
}
