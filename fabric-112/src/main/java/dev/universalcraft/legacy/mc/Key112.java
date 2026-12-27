package dev.universalcraft.legacy.mc;

import net.minecraft.util.Identifier;

/** Stands in for RegistryKey (1.16+): a registry's id paired with an entry's id. 1.12.2 has no such class. */
public final class Key112 {
    public final Key112 registry;
    public final Identifier id;

    private Key112(Key112 registry, Identifier id) {
        this.registry = registry;
        this.id = id;
    }

    static Key112 root(String path) {
        return new Key112(null, new Identifier("minecraft", path));
    }

    public static Key112 of(Key112 registry, Identifier id) {
        return new Key112(registry, id);
    }

    public Identifier getValue() {
        return id;
    }

    @Override
    public String toString() {
        return "ResourceKey[" + (registry == null ? "minecraft:root" : registry.id) + " / " + id + "]";
    }
}