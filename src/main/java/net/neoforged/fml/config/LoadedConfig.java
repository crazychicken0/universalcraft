package net.neoforged.fml.config;

import com.electronwill.nightconfig.core.CommentedConfig;

import java.nio.file.Path;

/** In-memory loaded-config value expected by newer NeoForge mods. */
public final class LoadedConfig implements IConfigSpec.ILoadedConfig {
    private final CommentedConfig config;
    private final Path path;
    private final ModConfig owner;

    public LoadedConfig(CommentedConfig config, Path path, ModConfig owner) {
        this.config = config;
        this.path = path;
        this.owner = owner;
    }

    @Override public CommentedConfig config() { return config; }
    public Path path() { return path; }

    @Override public void save() {
        if (owner.getSpec() instanceof net.neoforged.neoforge.common.ModConfigSpec spec) spec.save();
    }
}
