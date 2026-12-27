package net.neoforged.neoforge.server;

import net.minecraft.server.MinecraftServer;

public class ServerLifecycleHooks {
    private static volatile MinecraftServer current;

    public static MinecraftServer getCurrentServer() {
        return current;
    }

    /** Not part of NeoForge. */
    public static void setCurrentServer(MinecraftServer server) {
        current = server;
    }
}
