package net.minecraftforge.fml.config;

import com.electronwill.nightconfig.core.ConfigFormat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * What Forge does with config files. UniversalCraft reads and writes them in ForgeConfigSpec; this is here for the
 * libraries that reach into Forge's handler to have a file made before they read it.
 */
public class ConfigFileTypeHandler {
    static final ConfigFileTypeHandler TOML = new ConfigFileTypeHandler();

    private static boolean setupConfigFile(ModConfig config, Path file, ConfigFormat<?> format) throws IOException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        Files.createFile(file);
        format.initEmptyFile(file);
        return true;
    }
}