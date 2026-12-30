package dev.universalcraft.neo;

import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLPaths;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Every config a converted NeoForge mod registered, and when each is read. */
public final class NeoConfigs {
    private static final Map<String, ModConfig> CONFIGS = new LinkedHashMap<>();

    private NeoConfigs() {
    }

    public static synchronized void add(ModConfig config) {
        if (config.getSpec().isEmpty()) return;
        config.getSpec().validateSpec(config);
        if (CONFIGS.putIfAbsent(config.getFileName(), config) != null) throw new RuntimeException("Config conflict detected: " + config.getFileName());
        if (config.getType() == ModConfig.Type.STARTUP) load(config, null);
    }

    public static synchronized List<ModConfig> all() {
        return List.copyOf(CONFIGS.values());
    }

    private static void load(ModConfig c, Path override) {
        Path file = FMLPaths.CONFIGDIR.get().resolve(c.getFileName());
        if (override != null && Files.exists(override.resolve(c.getFileName()))) file = override.resolve(c.getFileName());
        c.load(file);
    }

    static void load(ModConfig.Type type) {
        for (ModConfig c : all()) if (c.getType() == type) load(c, null);
    }

    public static synchronized void loadConfigs(ModConfig.Type type, Path directory) {
        for (ModConfig c : all()) {
            if (c.getType() != type) continue;
            if (c.getSpec() instanceof net.neoforged.neoforge.common.ModConfigSpec spec && spec.isLoaded()) continue;
            load(c, directory);
        }
    }

    /** Server configs live with the others, unless the world has a copy of its own. */
    public static void worldStarting(Path world) {
        for (ModConfig c : all()) if (c.getType() == ModConfig.Type.SERVER) load(c, world.resolve("serverconfig"));
    }

    public static void worldStopped() {
        for (ModConfig c : all()) if (c.getType() == ModConfig.Type.SERVER) c.unload();
    }
}
