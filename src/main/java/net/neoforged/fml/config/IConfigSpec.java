package net.neoforged.fml.config;

/** NeoForge's own kind of config is the only one there can be here: others are written against a library Fabric lacks. */
public interface IConfigSpec {
    boolean isEmpty();

    void validateSpec(ModConfig config);
}
