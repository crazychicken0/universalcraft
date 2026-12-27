package dev.universalcraft.forge;

import dev.universalcraft.shim.T7Registries;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.EventPriority;

/** tinkers7's start: the channels of Forge's spawn and menu data, and the registries of data being loaded. */
public final class Tinkers7Bootstrap implements ModInitializer {
    @Override
    public void onInitialize() {
        if (FabricLoader.getInstance().isModLoaded("fabric-networking-api-v1")) {
            ForgeSpawnData.open();
            ForgeMenus.open();
        }
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, true, AddReloadListenerEvent.class,
                e -> T7Registries.loading(e.getRegistryAccess()));
    }
}