package dev.universalcraft.models;

import dev.universalcraft.forge.ForgeMods;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.model.loading.v1.PreparableModelLoadingPlugin;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraftforge.client.event.ModelEvent;
import org.slf4j.LoggerFactory;

/**
 * Forge's model system on 26.4: mods register their geometry loaders once, as Forge asked them while the client
 * started, and {@link ModelsLoadingPlugin} takes part in every model reload. It needs Fabric API's model loading and
 * renderer; without them, models of Forge's loaders stay as 26.4 reads their files.
 */
public final class ModelsClientBootstrap implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ForgeMods.post(mod -> new ModelEvent.RegisterGeometryLoaders());
        NeoGeometryLoaders.register();
        LoggerFactory.getLogger("UniversalCraft").info("Registered geometry loaders: {}", ModelsGeometryLoaders.names());
        FabricLoader loader = FabricLoader.getInstance();
        if (loader.isModLoaded("fabric-model-loading-api-v1") && loader.isModLoaded("fabric-renderer-api-v1")) {
            Plugin.register();
        } else {
            LoggerFactory.getLogger("UniversalCraft").warn("Fabric API's model loading is not installed: models of Forge's model loaders will not be drawn");
        }
    }

    private static final class Plugin {
        static void register() {
            PreparableModelLoadingPlugin.register(ModelsLoadingPlugin::load, new ModelsLoadingPlugin());
        }
    }
}
