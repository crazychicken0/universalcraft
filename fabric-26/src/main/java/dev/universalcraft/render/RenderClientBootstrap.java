package dev.universalcraft.render;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;

/** Rendering set up on the client, after Forge client setup (listed after ForgeClientBootstrap); 26.4's version. */
public final class RenderClientBootstrap implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        if (fluids()) RenderFluids.registerHandlers(); // before the first model reload, which bakes fluid models
    }

    /** Whether Fabric API's fluid rendering is installed; without it, Forge mods' fluids keep the game's fallback look. */
    public static boolean fluids() {
        return FabricLoader.getInstance().isModLoaded("fabric-rendering-fluids-v1");
    }
}
