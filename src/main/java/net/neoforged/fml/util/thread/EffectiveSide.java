package net.neoforged.fml.util.thread;

import net.minecraft.server.MinecraftServer;
import net.neoforged.fml.LogicalSide;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

public class EffectiveSide {
    public static LogicalSide get() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        return server != null && server.isSameThread() || FMLEnvironment.dist.isDedicatedServer() ? LogicalSide.SERVER : LogicalSide.CLIENT;
    }
}
