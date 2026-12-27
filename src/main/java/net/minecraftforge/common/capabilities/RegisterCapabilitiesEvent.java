package net.minecraftforge.common.capabilities;

import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

/** Posted to every converted mod's bus after construction, before registries are filled. */
public final class RegisterCapabilitiesEvent extends Event implements IModBusEvent {
    public RegisterCapabilitiesEvent() { }

    public <T> void register(Class<T> type) {
        CapabilityManager.INSTANCE.register(type);
    }
}
