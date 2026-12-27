package dev.universalcraft.forge;

import net.fabricmc.api.ModInitializer;

/** biomes26's start: Forge's biome modifier registries and their application to the biomes (ForgeBiomes). */
public final class Biomes26Bootstrap implements ModInitializer {
    @Override
    public void onInitialize() {
        ForgeBiomes.init();
    }
}
