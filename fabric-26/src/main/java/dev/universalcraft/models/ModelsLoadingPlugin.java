package dev.universalcraft.models;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.universalcraft.forge.ForgeMods;
import net.fabricmc.fabric.api.client.model.loading.v1.ExtraModelKey;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.PreparableModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.UnbakedExtraModel;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperUnbakedModel;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.client.resources.model.geometry.UnbakedGeometry;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceProvider;
import net.minecraftforge.client.event.ModelEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Reader;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Forge's model loading on Fabric's. At each resource reload, before models are read: every model file is kept as JSON
 * and mods are asked for their extra models (ModelEvent.RegisterAdditional). While models load, a file with a "loader"
 * one of Forge's loaders reads takes {@link ModelsGeometry26} as geometry. After baking, block models with such parts
 * draw them with model data ({@link ModelsBlockModel26}), and items whose model has a Forge loader are drawn by it
 * ({@link ModelsItemModel26}).
 */
public final class ModelsLoadingPlugin implements PreparableModelLoadingPlugin<ModelsLoadingPlugin.Data> {
    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft");
    private static final FileToIdConverter MODELS = FileToIdConverter.json("models");

    record Data(Map<Identifier, JsonObject> files, Set<Identifier> additional, ResourceProvider resources) {
    }

    static CompletableFuture<Data> load(PreparableReloadListener.SharedState state, Executor executor) {
        return CompletableFuture.supplyAsync(() -> {
            Map<Identifier, JsonObject> files = new HashMap<>();
            for (Map.Entry<Identifier, Resource> e : MODELS.listMatchingResources(state.resourceManager()).entrySet()) {
                try (Reader r = e.getValue().openAsReader()) {
                    JsonElement json = JsonParser.parseReader(r);
                    if (json.isJsonObject()) files.put(MODELS.fileToId(e.getKey()), json.getAsJsonObject());
                } catch (Exception ex) {
                    LOG.debug("Could not read model file {}: {}", e.getKey(), ex.toString());
                }
            }
            Set<Identifier> additional = new LinkedHashSet<>();
            ForgeMods.post(mod -> new ModelEvent.RegisterAdditional(additional));
            postNeoRegisterAdditional(additional);
            return new Data(files, additional, state.resourceManager());
        }, executor);
    }

    @SuppressWarnings("unchecked")
    private static void postNeoRegisterAdditional(Set<Identifier> additional) {
        if (dev.universalcraft.neo.NeoMods.converted().isEmpty()) return;
        try {
            Class<?> eventClass = Class.forName("net.neoforged.neoforge.client.event.ModelEvent$RegisterAdditional");
            var ctor = eventClass.getConstructor(Set.class);
            dev.universalcraft.neo.NeoMods.post(mod -> {
                try {
                    return (net.neoforged.bus.api.Event & net.neoforged.fml.event.IModBusEvent) ctor.newInstance(additional);
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            });
            LOG.info("UniversalCraft: NeoForge mods registered {} additional models", additional.size());
        } catch (ClassNotFoundException ignored) {
        } catch (ReflectiveOperationException e) {
            LOG.warn("UniversalCraft: NeoForge RegisterAdditional failed: {}", e.toString());
        }
    }

    @SuppressWarnings("unchecked")
    private static void postNeoBakingCompleted() {
        if (dev.universalcraft.neo.NeoMods.converted().isEmpty()) return;
        try {
            Class<?> eventClass = Class.forName("net.neoforged.neoforge.client.event.ModelEvent$BakingCompleted");
            var ctor = eventClass.getConstructors()[0];
            var mc = net.minecraft.client.Minecraft.getInstance();
            var manager = mc == null ? null : mc.getModelManager();
            var baked = ModelsLegacyModels.bakedMap();
            dev.universalcraft.neo.NeoMods.post(mod -> {
                try {
                    return (net.neoforged.bus.api.Event & net.neoforged.fml.event.IModBusEvent) ctor.newInstance(manager, baked, null);
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            });
            LOG.info("UniversalCraft: NeoForge BakingCompleted fired with {} baked models", baked.size());
        } catch (ClassNotFoundException ignored) {
        } catch (Throwable t) {
            LOG.warn("UniversalCraft: NeoForge BakingCompleted failed: {}", t.toString());
        }
    }

    @Override
    public void initialize(Data data, ModelLoadingPlugin.Context context) {
        NeoModelSwap.clear();
        ModelsGeometryLoaders.reload(data.resources());
        ModelsLegacyModels.reload(data.files(), data.additional());
        long legacyModels = data.files().entrySet().stream().filter(e -> e.getValue().has("loader")
                && e.getValue().get("loader").isJsonPrimitive()
                && Identifier.tryParse(e.getValue().get("loader").getAsString()) != null
                && ModelsGeometryLoaders.has(Identifier.tryParse(e.getValue().get("loader").getAsString()))).count();
        LOG.info("UniversalCraft: {} model files use registered Forge geometry loaders", legacyModels);
        Set<Identifier> unregisteredLoaders = new java.util.TreeSet<>();
        for (JsonObject model : data.files().values()) {
            if (!model.has("loader") || !model.get("loader").isJsonPrimitive()) continue;
            Identifier loader = Identifier.tryParse(model.get("loader").getAsString());
            if (loader != null && !ModelsGeometryLoaders.has(loader)) unregisteredLoaders.add(loader);
        }
        if (!unregisteredLoaders.isEmpty()) LOG.warn("UniversalCraft: model files name unregistered Forge geometry loaders: {}", unregisteredLoaders);
        // Fluids that came after client start: this runs before the reload bakes fluid models.
        if (dev.universalcraft.render.RenderClientBootstrap.fluids()) dev.universalcraft.render.RenderFluids.registerHandlers();
        context.modifyModelOnLoad().register((model, ctx) -> {
            if (model == null || !ModelsLegacyModels.usesForgeLoader(ctx.id())) return model;
            return new Unbaked(model, ctx.id());
        });
        context.modifyBlockModelAfterBake().register((model, ctx) -> {
            if (model == null) return null;
            return NeoModelSwap.wrap(ctx.state(), ModelsBlockModel26.wrap(model));
        });
        context.modifyItemModelAfterBake().register((model, ctx) -> {
            if (!(ctx.sourceModel() instanceof CuboidItemModelWrapper.Unbaked u)) return model;
            if (!dev.universalcraft.neo.NeoMods.converted().isEmpty() && ModelsLegacyModels.drawnByCode(u.model())) {
                return new NeoItemModel26(u.model(), model, ctx.transformation());
            }
            if (!ModelsLegacyModels.usesForgeLoader(u.model())) return model;
            return new ModelsItemModel26(u.model(), model, ctx.transformation());
        });
        // Models mods asked for by name, baked so that ModelManager.getModel finds them.
        var remaining = new java.util.concurrent.atomic.AtomicInteger(data.additional().size());
        if (data.additional().isEmpty()) {
            NeoModelSwap.fireModifyBakingResult();
            postNeoBakingCompleted();
        }
        for (Identifier id : data.additional()) {
            context.addModel(ExtraModelKey.create(id::toString), new Extra(id, remaining));
        }
    }

    /** A model file read by a Forge loader: its own geometry; everything else as 26.4 read the file. */
    private static final class Unbaked extends WrapperUnbakedModel {
        private final ModelsGeometry26 geometry;

        Unbaked(UnbakedModel wrapped, Identifier id) {
            super(wrapped);
            geometry = new ModelsGeometry26(id);
        }

        @Override
        public UnbakedGeometry geometry() {
            return geometry;
        }
    }

    /** An extra model of a mod, baked the old way. */
    private record Extra(Identifier id, java.util.concurrent.atomic.AtomicInteger remaining) implements UnbakedExtraModel<Object> {
        @Override
        public void resolveDependencies(ResolvableModel.Resolver resolver) {
        }

        @Override
        public Object bake(ModelBaker baker) {
            try {
                ModelsBaker26 legacy = new ModelsBaker26(baker, id::toString);
                var model = legacy.bake(id, dev.universalcraft.shim.ModelsModelStates.of(null));
                if (model != null) ModelsLegacyModels.baked(id, model);
                return model;
            } catch (RuntimeException | LinkageError e) {
                LOG.error("Could not bake extra model {}", id, e);
                return null;
            } finally {
                if (remaining.decrementAndGet() == 0) {
                    NeoModelSwap.fireModifyBakingResult();
                    postNeoBakingCompleted();
                }
            }
        }
    }
}
