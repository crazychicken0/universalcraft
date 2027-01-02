package dev.universalcraft.models;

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
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * A block's model on 26.4 when some of its parts come from Forge's model loaders. Those parts are drawn by their old
 * models, as Forge drew them: with the block entity's model data (handed to Fabric's renderer as render data), in each
 * render type the model asks for, quads by side. All other parts are drawn as the game draws them.
 */
public final class ModelsBlockModel26 implements BlockStateModel, FabricBlockStateModel {
    private final BlockStateModel wrapped;

    ModelsBlockModel26(BlockStateModel wrapped) {
        this.wrapped = wrapped;
    }

    /** The model, or this wrapper around it if any part of it is an old model. */
    static BlockStateModel wrap(BlockStateModel model) {
        List<BlockStateModelPart> parts = new ArrayList<>();
        try {
            model.collectParts(RandomSource.create(42L), parts);
        } catch (RuntimeException | LinkageError e) {
            return model;
        }
        for (BlockStateModelPart part : parts) if (legacy(part) != null) return new ModelsBlockModel26(model);
        return model;
    }

    static ModelsBakedModel legacy(BlockStateModelPart part) {
        return part instanceof SimpleModelWrapper w ? ModelsGeometry26.legacy(w.quads()) : null;
    }

    @Override
    public void collectParts(RandomSource random, List<BlockStateModelPart> parts) {
        wrapped.collectParts(random, parts);
    }

    @Override
    public Material.Baked particleMaterial() {
        return wrapped.particleMaterial();
    }

    @Override
    public int materialFlags() {
        return wrapped.materialFlags();
    }

    private static ModelData data(BlockAndTintGetter level, BlockPos pos) {
        Object data = level instanceof FabricBlockGetter g ? g.getBlockEntityRenderData(pos) : null;
        return data instanceof ModelData d ? d : ModelData.EMPTY;
    }

    @Override
    public void emitQuads(QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, Predicate<Direction> cullTest) {
        List<BlockStateModelPart> parts = new ArrayList<>();
        long seed = random.nextLong();
        random.setSeed(seed);
        wrapped.collectParts(random, parts);
        ModelData data = null;
        for (BlockStateModelPart part : parts) {
            ModelsBakedModel legacy = legacy(part);
            if (legacy == null) {
                ((FabricBlockStateModelPart) (Object) part).emitQuads(emitter, cullTest);
                continue;
            }
            if (data == null) data = data(level, pos);
            ModelData own = legacy.getModelData(level, pos, state, data);
            random.setSeed(seed);
            Iterable<RenderType> types = legacy.getRenderTypes(state, random, own);
            // A model that leaves the choice to its block's registered layer is asked for that layer, as Forge did: some
            // only give their quads to it.
            if (types == net.minecraftforge.client.ChunkRenderTypeSet.MATERIAL) {
                java.util.List<RenderType> registered = dev.universalcraft.shim.C27Render.registeredLayers(state.getBlock());
                if (registered != null) types = registered;
            }
            for (RenderType type : types) {
                ChunkSectionLayer layer = ModelsRenderTypes.layer(type);
                for (Direction side : SIDES) {
                    if (side != null && cullTest.test(side)) continue;
                    random.setSeed(seed);
                    for (ModelsBakedQuad q : legacy.getQuads(state, side, random, own, type)) ModelsEmit.emit(emitter, q, side, layer, null);
                }
            }
        }
    }

    private static final Direction[] SIDES = {null, Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

    /** What is drawn depends on model data, which the game does not see: nothing may be cached by geometry. */
    @Override
    public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
        return null;
    }

    /** Forge's particle by model data, such as the texture a retextured block took on. */
    @Override
    public Material.Baked particleMaterial(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        List<BlockStateModelPart> parts = new ArrayList<>();
        wrapped.collectParts(RandomSource.create(42L), parts);
        for (BlockStateModelPart part : parts) {
            ModelsBakedModel legacy = legacy(part);
            if (legacy == null) continue;
            ModelData own = legacy.getModelData(level, pos, state, data(level, pos));
            // A model may have no particle icon, or ask for one that is not there: the block's own then.
            try {
                var icon = legacy.getParticleIcon(own);
                if (icon != null) return new Material.Baked(icon, false);
            } catch (RuntimeException e) {
                break;
            }
        }
        return wrapped.particleMaterial();
    }
}
