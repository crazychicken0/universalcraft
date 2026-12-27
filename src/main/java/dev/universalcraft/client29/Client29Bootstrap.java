package dev.universalcraft.client29;

import net.fabricmc.api.ClientModInitializer;

/** The client side of area client29: Forge's RenderHighlightEvent.Block (see {@link Client29Highlights}). */
public final class Client29Bootstrap implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Client29Highlights.register();
    }
}
