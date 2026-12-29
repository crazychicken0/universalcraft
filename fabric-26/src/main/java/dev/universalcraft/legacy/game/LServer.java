package dev.universalcraft.legacy.game;

import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import net.minecraft.server.MinecraftServer;

public final class LServer {
    public static ListenableFuture<Object> func_152344_a(MinecraftServer server, Runnable task) {
        server.execute(task);
        return Futures.immediateFuture(null);
    }
}
