package net.neoforged.neoforge.client.event;

import net.neoforged.bus.api.Event;

/** Fired on the game's bus around each client tick; see dev.universalcraft.neo.mixin.client.MinecraftMixin. */
public abstract class ClientTickEvent extends Event {
    public ClientTickEvent() {
    }

    public static class Pre extends ClientTickEvent {
    }

    public static class Post extends ClientTickEvent {
    }
}
