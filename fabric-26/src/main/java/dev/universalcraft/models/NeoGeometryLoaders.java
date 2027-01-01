package dev.universalcraft.models;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import dev.universalcraft.shim.ModelsBakedModel;
import dev.universalcraft.shim.ModelsItemOverrides;
import dev.universalcraft.shim.ModelsModelBaker;
import dev.universalcraft.shim.ModelsModelState;
import dev.universalcraft.shim.ModelsUnbakedModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;
import net.minecraftforge.client.RenderTypeGroup;
import net.minecraftforge.client.model.geometry.IGeometryBakingContext;
import net.minecraftforge.client.model.geometry.IGeometryLoader;
import net.minecraftforge.client.model.geometry.IUnbakedGeometry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Geometry loaders that NeoForge 1.21.1 mods (Quark, Supplementaries, Zeta through Moonlight) register through
 * NeoForge's ModelEvent.RegisterGeometryLoaders. The converted NeoForge API layer holds these loaders as
 * {@code net.neoforged.neoforge.client.model.geometry.IGeometryLoader}; here they are wrapped into Forge's geometry
 * loader shape that the model system reads. The classes exist only at run time (nested NeoForge API jar), so the
 * bridge uses reflection.
 */
public final class NeoGeometryLoaders {
    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft");
    private static final Map<Identifier, IGeometryLoader<?>> WRAPPED = new LinkedHashMap<>();
    private static boolean looked;

    private NeoGeometryLoaders() {
    }

    /** Posts NeoForge's geometry-loader event once and adapts every registered loader for the model system. */
    public static void register() {
        if (looked) return;
        looked = true;
        if (dev.universalcraft.neo.NeoMods.converted().isEmpty()) return;
        Method read;
        Map<Identifier, Object> registered = new LinkedHashMap<>();
        try {
            Class<?> eventClass = Class.forName("net.neoforged.neoforge.client.event.ModelEvent$RegisterGeometryLoaders");
            Method readMethod = Class.forName("net.neoforged.neoforge.client.model.geometry.IGeometryLoader")
                    .getMethod("read", JsonObject.class, JsonDeserializationContext.class);
            var ctor = eventClass.getConstructor(Map.class);
            dev.universalcraft.neo.NeoMods.post(mod -> {
                try {
                    return (net.neoforged.bus.api.Event & net.neoforged.fml.event.IModBusEvent) ctor.newInstance(registered);
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            });
            // Keep NeoForge's own lookup table filled for mods that ask it directly.
            publishToNeoForge(registered);
            read = readMethod;
        } catch (ClassNotFoundException | NoSuchMethodException e) {
            LOG.info("UniversalCraft: NeoForge geometry loaders are not carried by any mod");
            return;
        } catch (ReflectiveOperationException e) {
            LOG.warn("UniversalCraft: NeoForge geometry loader registration failed: {}", e.toString());
            return;
        }
        int added = 0;
        for (Map.Entry<Identifier, Object> entry : registered.entrySet()) {
            Identifier name = entry.getKey();
            Object loader = entry.getValue();
            if (name == null || loader == null) continue;
            if (ModelsGeometryLoaders.has(name)) {
                LOG.warn("UniversalCraft: NeoForge geometry loader {} is already registered; keeping the first", name);
                continue;
            }
            Loader wrapped = new Loader(loader, read);
            ModelsGeometryLoaders.register(name, wrapped);
            WRAPPED.put(name, wrapped);
            added++;
        }
        added += registerBuiltinSeparateTransforms(read);
        LOG.info("UniversalCraft: registered {} NeoForge geometry loaders: {}", added, WRAPPED.keySet());
    }

    /**
     * NeoForge's own SeparateTransformsModel loader is added by NeoForge's client mod, which is not a converted mod
     * here. Supplementaries' quiver, flute and confetti popper item models name it.
     */
    private static int registerBuiltinSeparateTransforms(Method read) {
        Identifier name = Identifier.fromNamespaceAndPath("neoforge", "separate_transforms");
        if (ModelsGeometryLoaders.has(name)) return 0;
        try {
            Class<?> type = Class.forName("net.neoforged.neoforge.client.model.SeparateTransformsModel$Loader");
            Object instance = type.getField("INSTANCE").get(null);
            if (instance == null) return 0;
            Loader wrapped = new Loader(instance, read);
            ModelsGeometryLoaders.register(name, wrapped);
            WRAPPED.put(name, wrapped);
            return 1;
        } catch (ClassNotFoundException | NoSuchFieldException ignored) {
            return 0;
        } catch (ReflectiveOperationException e) {
            LOG.warn("UniversalCraft: could not register neoforge:separate_transforms: {}", e.toString());
            return 0;
        }
    }

    private static void publishToNeoForge(Map<Identifier, Object> registered) {
        try {
            Class<?> manager = Class.forName("net.neoforged.neoforge.client.model.geometry.GeometryLoaderManager");
            Field loaders = manager.getDeclaredField("LOADERS");
            loaders.setAccessible(true);
            loaders.set(null, com.google.common.collect.ImmutableMap.copyOf(registered));
            Field list = manager.getDeclaredField("LOADER_LIST");
            list.setAccessible(true);
            StringBuilder names = new StringBuilder();
            for (Identifier id : registered.keySet()) {
                if (names.length() > 0) names.append(", ");
                names.append(id);
            }
            list.set(null, names.toString());
        } catch (ClassNotFoundException | NoSuchFieldException ignored) {
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOG.warn("UniversalCraft: could not publish NeoForge geometry loaders to GeometryLoaderManager: {}", e.toString());
        }
    }

    /** Forge-shaped wrapper around a NeoForge {@code IGeometryLoader}. */
    private static final class Loader implements IGeometryLoader<Geometry> {
        private final Object loader;
        private final Method read;

        Loader(Object loader, Method read) {
            this.loader = loader;
            this.read = read;
        }

        @Override
        public Geometry read(JsonObject json, JsonDeserializationContext context) throws JsonParseException {
            try {
                Object unbaked = read.invoke(loader, json, context);
                return unbaked == null ? null : new Geometry(unbaked);
            } catch (InvocationTargetException e) {
                Throwable cause = e.getCause();
                if (cause instanceof RuntimeException runtime) throw runtime;
                if (cause instanceof Error error) throw error;
                throw new JsonParseException(cause);
            } catch (ReflectiveOperationException e) {
                throw new JsonParseException(e);
            }
        }
    }

    /** Forge-shaped wrapper around a NeoForge {@code IUnbakedGeometry}. */
    private static final class Geometry implements IUnbakedGeometry<Geometry> {
        private static volatile Class<?> contextType;
        private static volatile java.lang.reflect.Constructor<?> renderTypeGroup;
        private final Object unbaked;

        Geometry(Object unbaked) {
            this.unbaked = unbaked;
        }

        @Override
        public ModelsBakedModel bake(IGeometryBakingContext context, ModelsModelBaker baker,
                Function<SpriteId, TextureAtlasSprite> spriteGetter, ModelsModelState modelState,
                ModelsItemOverrides overrides, Identifier modelLocation) {
            try {
                Method bake = bakeMethod();
                return (ModelsBakedModel) bake.invoke(unbaked, neoContext(context), baker, spriteGetter, modelState, overrides);
            } catch (InvocationTargetException e) {
                Throwable cause = e.getCause();
                if (cause instanceof RuntimeException runtime) throw runtime;
                if (cause instanceof Error error) throw error;
                throw new RuntimeException(cause);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("NeoForge geometry bake", e);
            }
        }

        @Override
        @SuppressWarnings("unchecked")
        public void resolveParents(Function<Identifier, ModelsUnbakedModel> modelGetter, IGeometryBakingContext context) {
            try {
                Class<?> type = Class.forName("net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry");
                Method resolve = type.getMethod("resolveParents", Function.class, contextType());
                resolve.invoke(unbaked, modelGetter, neoContext(context));
            } catch (InvocationTargetException e) {
                Throwable cause = e.getCause();
                if (cause instanceof RuntimeException runtime) throw runtime;
                if (cause instanceof Error error) throw error;
                throw new RuntimeException(cause);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("NeoForge geometry resolveParents", e);
            }
        }

        @Override
        @SuppressWarnings("unchecked")
        public Set<String> getConfigurableComponentNames() {
            try {
                Class<?> type = Class.forName("net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry");
                Object names = type.getMethod("getConfigurableComponentNames").invoke(unbaked);
                return names instanceof Set<?> set ? (Set<String>) set : Set.of();
            } catch (ReflectiveOperationException e) {
                return Set.of();
            }
        }

        private static Method bakeMethod() throws ClassNotFoundException, NoSuchMethodException {
            Class<?> type = Class.forName("net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry");
            return type.getMethod("bake", contextType(), ModelsModelBaker.class, Function.class,
                    ModelsModelState.class, ModelsItemOverrides.class);
        }

        private static Class<?> contextType() throws ClassNotFoundException {
            Class<?> type = contextType;
            if (type == null) {
                contextType = type = Class.forName("net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext");
            }
            return type;
        }
    }

    /** A NeoForge {@code IGeometryBakingContext} that answers with the Forge context's values. */
    private static Object neoContext(IGeometryBakingContext context) {
        Class<?> type;
        try {
            type = Geometry.contextType();
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
        InvocationHandler handler = (proxy, method, args) -> {
            String name = method.getName();
            return switch (name) {
                case "getModelName" -> context.getModelName();
                case "hasMaterial" -> context.hasMaterial((String) args[0]);
                case "getMaterial" -> context.getMaterial((String) args[0]);
                case "isGui3d" -> context.isGui3d();
                case "useBlockLight" -> context.useBlockLight();
                case "useAmbientOcclusion" -> context.useAmbientOcclusion();
                case "getTransforms" -> context.getTransforms();
                case "getRootTransform" -> context.getRootTransform();
                case "getRenderTypeHint" -> context.getRenderTypeHint();
                case "isComponentVisible" -> context.isComponentVisible((String) args[0], (Boolean) args[1]);
                case "getRenderType" -> neoRenderTypes(context.getRenderType((Identifier) args[0]));
                case "equals" -> proxy == args[0];
                case "hashCode" -> System.identityHashCode(proxy);
                case "toString" -> "UniversalCraft NeoForge geometry context";
                default -> throw new UnsupportedOperationException("NeoForge IGeometryBakingContext." + name);
            };
        };
        return Proxy.newProxyInstance(NeoGeometryLoaders.class.getClassLoader(), new Class<?>[]{type}, handler);
    }

    private static Object neoRenderTypes(RenderTypeGroup group) {
        try {
            if (Geometry.renderTypeGroup == null) {
                Class<?> type = Class.forName("net.neoforged.neoforge.client.RenderTypeGroup");
                Geometry.renderTypeGroup = type.getConstructor(net.minecraft.client.renderer.rendertype.RenderType.class,
                        net.minecraft.client.renderer.rendertype.RenderType.class,
                        net.minecraft.client.renderer.rendertype.RenderType.class);
            }
            if (group == null || group.isEmpty()) {
                Class<?> type = Class.forName("net.neoforged.neoforge.client.RenderTypeGroup");
                return type.getField("EMPTY").get(null);
            }
            return Geometry.renderTypeGroup.newInstance(group.block(), group.entity(), group.entityFabulous());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("NeoForge RenderTypeGroup", e);
        }
    }
}
