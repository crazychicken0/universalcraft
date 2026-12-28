package dev.universalcraft.legacy.forge.fml.common.eventhandler;

/** Listeners are taken, but apart from registration the layer fires no events yet; each missing one is logged. */
public class EventBus {
    public void register(Object listener) {
        dev.universalcraft.legacy.Legacy.listen(listener instanceof Class<?> c ? c : listener.getClass(), listener instanceof Class<?> ? null : listener);
    }
}
