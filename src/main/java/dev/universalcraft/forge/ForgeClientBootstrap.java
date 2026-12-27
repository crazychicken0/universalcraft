package dev.universalcraft.forge;

import net.fabricmc.api.ClientModInitializer;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client setup, after every mod's common setup. */
public final class ForgeClientBootstrap implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        dev.universalcraft.gui.ForgeInput.beforeClientSetup();
        ForgeMods.post(FMLClientSetupEvent::new);
        ForgeBootstrap.finish();
    }
}
