package net.neoforged.fml.config;

import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.fml.event.config.ModConfigEvent;

import net.neoforged.neoforge.common.ModConfigSpec;
import java.nio.file.Path;
import net.neoforged.neoforge.common.ModConfigSpec;
import java.util.Locale;
import java.util.function.Function;

public final class ModConfig {
    public enum Type {
        COMMON, CLIENT, SERVER, STARTUP;

        public String extension() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private final Type type;
    private final IConfigSpec spec;
    private final ModContainer container;
    private final String fileName;
    private Path file;

    /** Not part of NeoForge. */
    public ModConfig(Type type, IConfigSpec spec, ModContainer container, String fileName) {
        if (!(spec instanceof ModConfigSpec)) throw new IllegalArgumentException("Unsupported kind of config: " + spec.getClass());
        this.type = type;
        this.spec = spec;
        this.container = container;
        this.fileName = fileName;
    }

    public Type getType() {
        return type;
    }

    public String getFileName() {
        return fileName;
    }

    public IConfigSpec getSpec() {
        return spec;
    }

    public IConfigSpec.ILoadedConfig getLoadedConfig() {
        if (file == null || !(spec instanceof ModConfigSpec loaded) || !loaded.isLoaded()) return null;
        return new LoadedConfig(loaded.loadedConfig(), file, this);
    }

    /** Applies the parsed editable config while retaining this config's file lifecycle. */
    @SuppressWarnings("rawtypes")
    public void setConfig(LoadedConfig loaded, Function transform) {
        Object value = transform.apply(loaded);
        if (value instanceof IConfigSpec.ILoadedConfig next && spec instanceof ModConfigSpec target) {
            target.acceptConfig(next.config());
        } else if (spec instanceof ModConfigSpec target) {
            target.acceptConfig(loaded.config());
        }
    }

    public String getModId() {
        return container.getModId();
    }

    public Path getFullPath() {
        return file;
    }

    /** Not part of NeoForge: reads the file, creating or correcting it as needed. */
    public void load(Path from) {
        file = from;
        ((ModConfigSpec) spec).load(from, () -> container.acceptEvent(new ModConfigEvent.Reloading(this)));
        container.acceptEvent(new ModConfigEvent.Loading(this));
    }

    /** Not part of NeoForge. */
    public void unload() {
        if (file == null) return;
        container.acceptEvent(new ModConfigEvent.Unloading(this));
        ((ModConfigSpec) spec).unload();
        file = null;
    }
}
