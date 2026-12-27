package dev.universalcraft.models;

import net.minecraft.resources.Identifier;
import net.minecraftforge.client.model.CompositeModel;
import net.minecraftforge.client.model.geometry.IGeometryLoader;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Forge's geometry loaders by the name model files give in "loader": Forge's own and those mods register. */
public final class ModelsGeometryLoaders {
    private static final Map<Identifier, IGeometryLoader<?>> LOADERS = new ConcurrentHashMap<>();

    static {
        LOADERS.put(Identifier.fromNamespaceAndPath("forge", "composite"), CompositeModel.Loader.INSTANCE);
    }

    private ModelsGeometryLoaders() {}

    public static void register(Identifier name, IGeometryLoader<?> loader) {
        if (LOADERS.putIfAbsent(name, loader) != null) throw new IllegalStateException("Geometry loader already registered: " + name);
    }

    public static IGeometryLoader<?> get(Identifier name) {
        return LOADERS.get(name);
    }

    public static boolean has(Identifier name) {
        return LOADERS.containsKey(name);
    }

    public static Set<Identifier> names() {
        return Set.copyOf(LOADERS.keySet());
    }
}
