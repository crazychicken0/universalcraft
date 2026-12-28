package dev.universalcraft.legacy.forge.registries;

import net.minecraft.resources.Identifier;

public interface IForgeRegistryEntry<V> {
    V setRegistryName(Identifier name);

    Identifier getRegistryName();

    class Impl<V extends IForgeRegistryEntry<V>> implements IForgeRegistryEntry<V> {
        private Identifier registryName;

        public Impl() {
        }

        @SuppressWarnings("unchecked")
        public final V setRegistryName(String name) {
            String full = name.indexOf(':') >= 0 ? name : dev.universalcraft.legacy.Legacy.currentMod() + ":" + name;
            return setRegistryName(Identifier.parse(full.toLowerCase(java.util.Locale.ROOT)));
        }

        @Override
        @SuppressWarnings("unchecked")
        public V setRegistryName(Identifier name) {
            registryName = name;
            return (V) this;
        }

        @Override
        public Identifier getRegistryName() {
            return registryName;
        }
    }
}
