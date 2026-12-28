package dev.universalcraft.legacy.forge.registries;

public interface IForgeRegistry<V> extends Iterable<V> {
    void register(IForgeRegistryEntry<?> entry);
}
