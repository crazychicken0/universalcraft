package dev.universalcraft.legacy.forge.fml.common.event;

import java.io.File;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class FMLPreInitializationEvent {
    private final String mod;

    public FMLPreInitializationEvent(String mod) {
        this.mod = mod;
    }

    public File getSuggestedConfigurationFile() {
        return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve(mod + ".cfg").toFile();
    }

    public Logger getModLog() {
        return LogManager.getLogger(mod);
    }
}
