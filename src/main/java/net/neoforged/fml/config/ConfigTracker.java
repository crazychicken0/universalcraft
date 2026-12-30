package net.neoforged.fml.config;

import dev.universalcraft.neo.NeoConfigs;
import net.neoforged.fml.ModContainer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.nio.file.Path;
import java.util.function.Function;

/**
 * FML's tracker of config files. UniversalCraft loads configs itself (NeoConfigs); this takes a registration, and
 * holds the logger that some mods replace to quieten it, to which nothing is logged.
 */
public class ConfigTracker {
    private static final Logger LOGGER = LoggerFactory.getLogger(ConfigTracker.class);
    public static final ConfigTracker INSTANCE = new ConfigTracker();

    public ModConfig registerConfig(ModConfig.Type type, IConfigSpec spec, ModContainer container, String fileName) {
        ModConfig config = new ModConfig(type, spec, container, fileName);
        NeoConfigs.add(config);
        return config;
    }

    @SuppressWarnings("rawtypes")
    public void loadConfig(ModConfig config, Path path, Function transform) {
        config.load(path);
        if (transform != null) transform.apply(config);
    }

    public void loadConfigs(ModConfig.Type type, Path directory) {
        NeoConfigs.loadConfigs(type, directory);
    }
}
