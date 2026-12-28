package net.minecraftforge.server;

import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;

/** Forge's way to the running server. */
public class ServerLifecycleHooks {
    private static volatile MinecraftServer current;

    @Nullable
    public static MinecraftServer getCurrentServer() {
        return current;
    }

    /** Not part of Forge: told by the loading code when a server starts and when it has stopped. */
    public static void setCurrentServer(@Nullable MinecraftServer server) {
        current = server;
    }
}