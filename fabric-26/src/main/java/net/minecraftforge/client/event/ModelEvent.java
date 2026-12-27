package net.minecraftforge.client.event;

import dev.universalcraft.models.ModelsGeometryLoaders;
import net.minecraft.resources.Identifier;
import net.minecraftforge.client.model.geometry.IGeometryLoader;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.event.IModBusEvent;

import java.util.Set;

/**
 * Forge's model events, on each mod's bus. Posted by {@link dev.universalcraft.models.ModelsClientBootstrap} (geometry
 * loaders, once at start) and {@link dev.universalcraft.models.ModelsLoadingPlugin} (extra models, at each resource
 * reload, before models are read).
 */
public abstract class ModelEvent extends Event implements IModBusEvent {
    protected ModelEvent() {
    }

    /** Forge's loaders of model files with a "loader" key, under the registering mod's namespace. */
    public static class RegisterGeometryLoaders extends ModelEvent {
        public RegisterGeometryLoaders() {
        }

        public void register(String name, IGeometryLoader<?> loader) {
            Identifier key = Identifier.fromNamespaceAndPath(ModLoadingContext.get().getActiveNamespace(), name);
            ModelsGeometryLoaders.register(key, loader);
        }
    }

    /** Models to load and bake though no block or item names them; mods look them up in the model manager. */
    public static class RegisterAdditional extends ModelEvent {
        private final Set<Identifier> models;

        public RegisterAdditional(Set<Identifier> models) {
            this.models = models;
        }

        public void register(Identifier model) {
            models.add(model);
        }
    }
}
