package net.minecraftforge.fml.config;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.javafmlmod.FMLModContainer;

import java.nio.file.Path;
import java.util.Locale;

public class ModConfig {
    public enum Type {
        COMMON,
        CLIENT,
        SERVER;

        public String extension() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private final Type type;
    private final IConfigSpec<?> spec;
    private final ModContainer container;
    private final String fileName;
    private Path file;

    public ModConfig(Type type, IConfigSpec<?> spec, ModContainer container, String fileName) {
        if (!(spec instanceof ForgeConfigSpec)) throw new IllegalArgumentException("Unsupported kind of config: " + spec.getClass());
        this.type = type;
        this.spec = spec;
        this.container = container;
        this.fileName = fileName;
    }

    public ModConfig(Type type, IConfigSpec<?> spec, ModContainer container) {
        this(type, spec, container, container.getModId() + "-" + type.extension() + ".toml");
    }

    public Type getType() {
        return type;
    }

    public String getFileName() {
        return fileName;
    }

    @SuppressWarnings("unchecked")
    public <T extends IConfigSpec<T>> IConfigSpec<T> getSpec() {
        return (IConfigSpec<T>) spec;
    }

    /** As Forge: what reads and writes config files. */
    public ConfigFileTypeHandler getHandler() {
        return ConfigFileTypeHandler.TOML;
    }

    public String getModId() {
        return container.getModId();
    }

    public Path getFullPath() {
        return file;
    }

    public void save() {
        ((ForgeConfigSpec) spec).save();
    }

    /** Puts other values in place of the file's, as Forge's config sync does, and tells the mod. */
    private void setConfigData(com.electronwill.nightconfig.core.CommentedConfig data) {
        ((ForgeConfigSpec) spec).acceptConfig(data);
        if (data instanceof com.electronwill.nightconfig.core.file.FileConfig from) file = from.getNioPath();
        post(new ModConfigEvent.Reloading(this));
    }

    /** Not part of Forge: reads the file from {@code dir}, creating or correcting it as needed. */
    public void load(Path dir) {
        file = dir.resolve(fileName);
        ((ForgeConfigSpec) spec).load(file, () -> post(new ModConfigEvent.Reloading(this)));
        post(new ModConfigEvent.Loading(this));
    }

    /** Not part of Forge. */
    public void unload() {
        if (file == null) return;
        post(new ModConfigEvent.Unloading(this));
        ((ForgeConfigSpec) spec).unload();
        file = null;
    }

    private void post(ModConfigEvent event) {
        if (container instanceof FMLModContainer mod) mod.getEventBus().post(event);
    }
}
