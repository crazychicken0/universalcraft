package dev.universalcraft.render;

import net.fabricmc.api.ClientModInitializer;

/** Rendering set up on the client, after Forge client setup (listed after ForgeClientBootstrap). */
public final class RenderClientBootstrap implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        try {
            Class.forName("net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry");
        } catch (ClassNotFoundException e) {
            return; // without Fabric API, Forge mods' fluids keep the game's fallback look
        }
        RenderFluids.registerHandlers();
    }
}
