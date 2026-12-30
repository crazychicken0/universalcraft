package net.neoforged.fml.config;

/** NeoForge's own kind of config is the only one there can be here: others are written against a library Fabric lacks. */
public interface IConfigSpec {
    boolean isEmpty();

    void validateSpec(ModConfig config);

    /** NeoForge's in-memory view of a loaded config. */
    interface ILoadedConfig {
        com.electronwill.nightconfig.core.CommentedConfig config();

        void save();
    }
}
