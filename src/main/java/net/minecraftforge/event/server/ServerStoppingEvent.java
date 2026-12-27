package net.minecraftforge.event.server;

import net.minecraft.server.MinecraftServer;

/**
 * Forge's event as the server begins to stop, before levels and players are saved (Fabric API's SERVER_STOPPING, at
 * the start of MinecraftServer.stopServer: Tinkers10Bootstrap). Forge posts it just before stopServer, and not after a crash.
 */
public class ServerStoppingEvent extends ServerLifecycleEvent {
    public ServerStoppingEvent(MinecraftServer server) {
        super(server);
    }
}