package dev.universalcraft.models;

import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceProvider;
import net.minecraftforge.client.model.CompositeModel;
import net.minecraftforge.client.model.geometry.IGeometryLoader;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Forge's geometry loaders by the name model files give in "loader": Forge's own and those mods register. */
public final class ModelsGeometryLoaders {
    private static final Map<Identifier, IGeometryLoader<?>> LOADERS = new ConcurrentHashMap<>();
    private static volatile ResourceProvider resources = ResourceProvider.EMPTY;

    static {
        IGeometryLoader<ObjModel> obj = (json, context) -> ObjModel.read(json, resources);
        for (String namespace : new String[]{"forge", "neoforge"}) {
            LOADERS.put(Identifier.fromNamespaceAndPath(namespace, "composite"), CompositeModel.Loader.INSTANCE);
            LOADERS.put(Identifier.fromNamespaceAndPath(namespace, "obj"), obj);
        }
    }

    private ModelsGeometryLoaders() {}

    /** OBJ and material files must come from the same resource packs as this reload's JSON. */
    static void reload(ResourceProvider provider) {
        resources = provider;
    }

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
