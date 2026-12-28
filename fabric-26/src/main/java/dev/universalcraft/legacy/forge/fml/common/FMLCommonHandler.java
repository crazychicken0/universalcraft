package dev.universalcraft.legacy.forge.fml.common;

import net.minecraft.server.MinecraftServer;

public class FMLCommonHandler {
    private static final FMLCommonHandler INSTANCE = new FMLCommonHandler();

    public static FMLCommonHandler instance() {
        return INSTANCE;
    }

    public MinecraftServer getMinecraftServerInstance() {
        return dev.universalcraft.legacy.Legacy.server();
    }
}
