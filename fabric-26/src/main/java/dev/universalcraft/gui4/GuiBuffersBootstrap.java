package dev.universalcraft.gui4;

import dev.universalcraft.shim.GuiBufferPictures;
import dev.universalcraft.shim.GuiBufferSource;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;
import net.fabricmc.loader.api.FabricLoader;

/** Registers the renderer of what old mods drew into GUI buffer sources (GuiBufferSource), with Fabric API. */
public final class GuiBuffersBootstrap implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        if (!FabricLoader.getInstance().isModLoaded("fabric-rendering-v1")) return;
        PictureInPictureRendererRegistry.register(context -> new GuiBufferPictures());
        GuiBufferSource.registered();
    }
}
