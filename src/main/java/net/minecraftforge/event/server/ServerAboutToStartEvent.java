package net.minecraftforge.event.server;

import net.minecraft.server.MinecraftServer;

/** Forge: the server is about to start; data is loaded, no level is yet. */
public class ServerAboutToStartEvent extends ServerLifecycleEvent {
    public ServerAboutToStartEvent(MinecraftServer server) {
        super(server);
    }
}