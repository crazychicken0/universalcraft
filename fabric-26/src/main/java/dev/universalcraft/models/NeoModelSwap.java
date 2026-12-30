package dev.universalcraft.models;

import dev.universalcraft.neo.NeoMods;
import dev.universalcraft.shim.ModelsBakedModel;
import dev.universalcraft.shim.ModelsBakedQuad;
import net.fabricmc.fabric.api.blockgetter.v2.FabricBlockGetter;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.client.renderer.v1.model.FabricBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.model.FabricBlockStateModelPart;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * Fires NeoForge's {@code ModelEvent.ModifyBakingResult} with a map of block-state and extra models keyed by
 * {@link Identifier}, then draws any replaced block-state model through its {@link ModelsBakedModel} wrapper with
 * {@link ModelData}.
 */
public final class NeoModelSwap {
    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft");
    private static final Direction[] SIDES = {null, Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

    private static final Map<Identifier, BlockState> LOCATION_TO_STATE = new ConcurrentHashMap<>();
    private static final Map<BlockState, BlockStateModel> BAKED_STATES = new ConcurrentHashMap<>();
    private static final Map<BlockState, ModelsBakedModel> SWAPPED_STATES = new ConcurrentHashMap<>();
    private static volatile boolean fired;

    private NeoModelSwap() {}

    public static void clear() {
        LOCATION_TO_STATE.clear();
        BAKED_STATES.clear();
        SWAPPED_STATES.clear();
        fired = false;
    }

    /** Deterministic model location for a block state, matching {@code BlockModelShaper.stateToModelLocation}. */
    public static Identifier locationFor(Identifier blockId, BlockState state) {
        int idx = state.getBlock().getStateDefinition().getPossibleStates().indexOf(state);
        Identifier loc = Identifier.fromNamespaceAndPath(blockId.getNamespace(), blockId.getPath() + "__ucstate_" + idx);
        LOCATION_TO_STATE.put(loc, state);
        return loc;
    }

    /** {@code ModelResourceLocation(Identifier, String)} collapsed onto {@link Identifier}. */
    public static Identifier itemLocation(Identifier id, String variant) {
        return id;
    }

    public static ModelsBakedModel swapped(BlockState state) {
        return SWAPPED_STATES.get(state);
    }

    /** Records a baked block-state model and wraps it so replacements from ModifyBakingResult take effect. */
    static BlockStateModel wrap(BlockState state, BlockStateModel model) {
        if (model == null || NeoMods.converted().isEmpty()) return model;
        BlockStateModel inner = model instanceof Swappable s ? s.wrapped : model;
        BAKED_STATES.put(state, inner);
        return new Swappable(state, inner);
    }

    /** Fires {@code ModelEvent$ModifyBakingResult} once per resource reload after baking finishes. */
    @SuppressWarnings("unchecked")
    public static void fireModifyBakingResult() {
        if (fired || NeoMods.converted().isEmpty()) return;
        fired = true;
        try {
            Class<?> eventClass = Class.forName("net.neoforged.neoforge.client.event.ModelEvent$ModifyBakingResult",
                    false, NeoModelSwap.class.getClassLoader());
            Constructor<?> ctor = findConstructor(eventClass);
            if (ctor == null) {
                LOG.warn("UniversalCraft: no suitable constructor found on ModelEvent$ModifyBakingResult");
                return;
            }
            Map<Identifier, ModelsBakedModel> models = new LinkedHashMap<>();
            Map<Identifier, ModelsBakedModel> originals = new HashMap<>();
            for (Map.Entry<BlockState, BlockStateModel> e : BAKED_STATES.entrySet()) {
                BlockState state = e.getKey();
                Identifier blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
                Identifier loc = locationFor(blockId, state);
                ModelsBakedModel baked = legacyOf(e.getValue());
                models.put(loc, baked);
                originals.put(loc, baked);
            }
            for (Map.Entry<Identifier, ModelsBakedModel> e : ModelsLegacyModels.bakedMap().entrySet()) {
                models.putIfAbsent(e.getKey(), e.getValue());
                originals.putIfAbsent(e.getKey(), e.getValue());
            }
            Object[] args = new Object[ctor.getParameterCount()];
            Class<?>[] params = ctor.getParameterTypes();
            for (int i = 0; i < params.length; i++) {
                if (Map.class.isAssignableFrom(params[i])) args[i] = models;
            }
            NeoMods.post(mod -> {
                try {
                    return (net.neoforged.bus.api.Event & net.neoforged.fml.event.IModBusEvent) ctor.newInstance(args);
                } catch (ReflectiveOperationException ex) {
                    throw new IllegalStateException("ModelEvent$ModifyBakingResult", ex);
                }
            });
            int swappedBlocks = 0;
            int swappedOther = 0;
            for (Map.Entry<Identifier, ModelsBakedModel> e : models.entrySet()) {
                ModelsBakedModel now = e.getValue();
                if (now == null || now == originals.get(e.getKey())) continue;
                BlockState state = LOCATION_TO_STATE.get(e.getKey());
                if (state != null) {
                    SWAPPED_STATES.put(state, now);
                    swappedBlocks++;
                } else {
                    ModelsLegacyModels.baked(e.getKey(), now);
                    swappedOther++;
                }
            }
            LOG.info("UniversalCraft: NeoForge ModifyBakingResult fired ({} models, {} block states swapped, {} other swapped)",
                    models.size(), swappedBlocks, swappedOther);
        } catch (ClassNotFoundException ignored) {
        } catch (Throwable t) {
            LOG.warn("UniversalCraft: NeoForge ModifyBakingResult failed: {}", t.toString());
        }
    }

    private static Constructor<?> findConstructor(Class<?> eventClass) {
        for (Constructor<?> c : eventClass.getConstructors()) {
            Class<?>[] p = c.getParameterTypes();
            if (p.length >= 1 && Map.class.isAssignableFrom(p[0])) return c;
        }
        return null;
    }

    private static ModelsBakedModel legacyOf(BlockStateModel model) {
        if (model instanceof ModelsBlockModel26) {
            List<BlockStateModelPart> parts = new ArrayList<>();
            model.collectParts(RandomSource.create(42L), parts);
            if (parts.size() == 1) {
                ModelsBakedModel legacy = ModelsBlockModel26.legacy(parts.getFirst());
                if (legacy != null) return legacy;
            }
        }
        return ModelsEmit.from26(model);
    }

    private static ModelData data(BlockAndTintGetter level, BlockPos pos) {
        Object data = level instanceof FabricBlockGetter g ? g.getBlockEntityRenderData(pos) : null;
        return data instanceof ModelData d ? d : ModelData.EMPTY;
    }

    /** Delegating block-state model that switches to the mod-swapped {@link ModelsBakedModel} once present. */
    static final class Swappable implements BlockStateModel, FabricBlockStateModel {
        final BlockState state;
        final BlockStateModel wrapped;

        Swappable(BlockState state, BlockStateModel wrapped) {
            this.state = state;
            this.wrapped = wrapped;
        }

        @Override
        public void collectParts(RandomSource random, List<BlockStateModelPart> parts) {
            if (SWAPPED_STATES.get(state) != null) return;
            wrapped.collectParts(random, parts);
        }

        @Override
        public Material.Baked particleMaterial() {
            ModelsBakedModel swapped = SWAPPED_STATES.get(state);
            if (swapped != null) {
                var icon = swapped.getParticleIcon();
                if (icon != null) return new Material.Baked(icon, false);
            }
            return wrapped.particleMaterial();
        }

        @Override
        public Material.Baked particleMaterial(BlockAndTintGetter level, BlockPos pos, BlockState s) {
            ModelsBakedModel swapped = SWAPPED_STATES.get(s);
            if (swapped != null) {
                ModelData own = swapped.getModelData(level, pos, s, data(level, pos));
                var icon = swapped.getParticleIcon(own);
                if (icon != null) return new Material.Baked(icon, false);
            }
            return wrapped instanceof FabricBlockStateModel f ? f.particleMaterial(level, pos, s) : wrapped.particleMaterial();
        }

        @Override
        public int materialFlags() {
            return wrapped.materialFlags();
        }

        @Override
        public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState s, RandomSource random) {
            if (SWAPPED_STATES.get(s) != null) return null;
            return wrapped instanceof FabricBlockStateModel f ? f.createGeometryKey(level, pos, s, random) : null;
        }

        @Override
        public void emitQuads(QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState s,
                              RandomSource random, Predicate<Direction> cullTest) {
            ModelsBakedModel swapped = SWAPPED_STATES.get(s);
            if (swapped == null) {
                if (wrapped instanceof FabricBlockStateModel f) {
                    f.emitQuads(emitter, level, pos, s, random, cullTest);
                } else {
                    List<BlockStateModelPart> parts = new ArrayList<>();
                    wrapped.collectParts(random, parts);
                    for (BlockStateModelPart part : parts) {
                        ((FabricBlockStateModelPart) (Object) part).emitQuads(emitter, cullTest);
                    }
                }
                return;
            }
            long seed = random.nextLong();
            ModelData own = swapped.getModelData(level, pos, s, data(level, pos));
            random.setSeed(seed);
            for (RenderType type : swapped.getRenderTypes(s, random, own)) {
                ChunkSectionLayer layer = ModelsRenderTypes.layer(type);
                for (Direction side : SIDES) {
                    if (side != null && cullTest.test(side)) continue;
                    random.setSeed(seed);
                    for (ModelsBakedQuad q : swapped.getQuads(s, side, random, own, type)) {
                        ModelsEmit.emit(emitter, q, side, layer, null);
                    }
                }
            }
        }
    }
}
