package net.neoforged.neoforge.client.event;

import net.neoforged.fml.event.IModBusEvent;
import net.neoforged.neoforge.event.SortedReloadListenerEvent;

/** Fired on each mod's bus just before the game first loads its resources. */
public class AddClientReloadListenersEvent extends SortedReloadListenerEvent implements IModBusEvent {
    /** Not part of NeoForge in this form. */
    public AddClientReloadListenersEvent() {
    }
}
