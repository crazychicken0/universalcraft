package dev.universalcraft.legacy.forge.event;

import dev.universalcraft.legacy.forge.fml.common.eventhandler.Event;
import dev.universalcraft.legacy.forge.registries.IForgeRegistry;
import com.google.common.collect.ImmutableList;
import net.minecraft.resources.Identifier;

public class RegistryEvent extends Event {
    public static class Register<T> extends RegistryEvent {
        private final IForgeRegistry<T> registry;

        public Register(IForgeRegistry<T> registry) {
            this.registry = registry;
        }

        public IForgeRegistry<T> getRegistry() {
            return registry;
        }
    }

    /** Old worlds are not read, so no mapping is ever missing. */
    public static class MissingMappings<T> extends RegistryEvent {
        public ImmutableList<Mapping<T>> getMappings() {
            return ImmutableList.of();
        }

        public static class Mapping<T> {
            public Identifier key;

            public void ignore() {
            }
        }
    }
}
