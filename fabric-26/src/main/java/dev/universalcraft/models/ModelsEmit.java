package dev.universalcraft.models;

import dev.universalcraft.shim.ModelsBakedModel;
import dev.universalcraft.shim.ModelsBakedQuad;
import dev.universalcraft.shim.ModelsItemOverrides;
import dev.universalcraft.shim.ModelsVertices;
import dev.universalcraft.shim.RenderModels;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadAtlas;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.ChunkRenderTypeSet;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Between quads of old vertex data and 26.4's: as game quads, and into Fabric's quad emitters. */
public final class ModelsEmit {
    private ModelsEmit() {}

    /**
     * An old quad as a game quad. A game quad keeps positions, texture coordinates and its material: colours and normals
     * of the old data are dropped, and light baked into it (Forge's emissive quads) becomes the quad's light emission.
     */
    public static BakedQuad toVanilla(ModelsBakedQuad q) {
        int[] v = q.getVertices();
        Vector3fc[] p = new Vector3fc[4];
        long[] uv = new long[4];
        for (int i = 0; i < 4; i++) {
            p[i] = new Vector3f(ModelsVertices.x(v, i), ModelsVertices.y(v, i), ModelsVertices.z(v, i));
            uv[i] = UVPair.pack(ModelsVertices.u(v, i), ModelsVertices.v(v, i));
        }
        TextureAtlasSprite sprite = q.getSprite();
        BakedQuad.MaterialInfo info = BakedQuad.MaterialInfo.of(new Material.Baked(sprite, false), sprite.contents().transparency(), q.getTintIndex(),
                q.isShade() ? null : Direction.UP, emission(v));
        return new BakedQuad(p[0], p[1], p[2], p[3], uv[0], uv[1], uv[2], uv[3], q.getDirection(), info);
    }

    /**
     * A quad of no area. A model whose quads all depend on model data has none without it, and an empty collection is
     * one shared object; this one quad keeps the collection the model's own, so it can be told apart. It draws nothing.
     */
    static BakedQuad placeholder(TextureAtlasSprite sprite) {
        Vector3f p = new Vector3f(0.5F, 0.5F, 0.5F);
        BakedQuad.MaterialInfo info = BakedQuad.MaterialInfo.of(new Material.Baked(sprite, false), sprite.contents().transparency(), -1, null, 0);
        return new BakedQuad(p, p, p, p, 0L, 0L, 0L, 0L, Direction.UP, info);
    }

    /** The light every vertex has at least, as a level from 0 to 15. */
    private static int emission(int[] v) {
        int min = 15;
        for (int i = 0; i < 4; i++) {
            int light = ModelsVertices.light(v, i);
            min = Math.min(min, Math.max((light & 0xFFFF) >> 4, (light >>> 16) >> 4));
        }
        return min;
    }

    /** A game quad as an old one, laid out as the old game baked them. */
    public static ModelsBakedQuad fromVanilla(BakedQuad q) {
        return new ModelsBakedQuad(RenderModels.quadVertices(q), q.materialInfo().tintIndex(), q.direction(), q.materialInfo().sprite(),
                q.materialInfo().shadeDirectionOverride() == null, true);
    }

    /**
     * Emits an old quad with everything it holds: per-vertex colour, light and normal. {@code layer} is the chunk layer
     * (null: the texture decides) and {@code itemType} the item render type (null: the texture decides).
     */
    public static void emit(QuadEmitter e, ModelsBakedQuad q, Direction cullFace, ChunkSectionLayer layer, RenderType itemType) {
        int[] v = q.getVertices();
        TextureAtlasSprite sprite = q.getSprite();
        for (int i = 0; i < 4; i++) {
            e.pos(i, ModelsVertices.x(v, i), ModelsVertices.y(v, i), ModelsVertices.z(v, i));
            e.color(i, ModelsVertices.argb(v, i));
            e.uv(i, ModelsVertices.u(v, i), ModelsVertices.v(v, i));
            e.lightmap(i, ModelsVertices.light(v, i));
            if (ModelsVertices.hasNormal(v, i)) {
                e.normal(i, ModelsVertices.normal(v, i, 0), ModelsVertices.normal(v, i, 1), ModelsVertices.normal(v, i, 2));
            }
        }
        e.nominalFace(q.getDirection());
        e.cullFace(cullFace);
        e.tintIndex(q.getTintIndex());
        e.ambientOcclusion(q.hasAmbientOcclusion() ? TriState.DEFAULT : TriState.FALSE);
        e.shadeDirectionOverride(q.isShade() ? null : Direction.UP);
        // A sprite a mod made itself belongs to neither of the atlases a quad can name.
        QuadAtlas atlas = sprite == null ? null : QuadAtlas.ofLocation(sprite.atlasLocation());
        if (atlas != null) e.atlas(atlas);
        e.chunkLayer(layer != null ? layer : sprite != null ? ChunkSectionLayer.byTransparency(sprite.contents().transparency()) : ChunkSectionLayer.SOLID);
        if (itemType != null) e.itemRenderType(sprite == null ? itemType : ofAtlas(itemType, sprite));
        e.emit();
    }

    /**
     * Forge's item sheets drew from the block atlas, which held the item textures too; 26.4 has a sheet per atlas. An
     * item sheet is swapped for the one of the atlas its quad's sprite is in, or the quad would sample the wrong texture.
     */
    private static RenderType ofAtlas(RenderType type, TextureAtlasSprite sprite) {
        if (TextureAtlas.LOCATION_BLOCKS.equals(sprite.atlasLocation())) {
            if (type == Sheets.cutoutItemSheet()) return Sheets.cutoutBlockItemSheet();
            if (type == Sheets.translucentItemSheet()) return Sheets.translucentBlockItemSheet();
        } else if (TextureAtlas.LOCATION_ITEMS.equals(sprite.atlasLocation())) {
            if (type == Sheets.cutoutBlockItemSheet()) return Sheets.cutoutItemSheet();
            if (type == Sheets.translucentBlockItemSheet()) return Sheets.translucentItemSheet();
        }
        return type;
    }

    /** A game block model as an old baked model, for mods that ask the game for models and draw them themselves. */
    public static ModelsBakedModel from26(BlockStateModel model) {
        return new From26(model);
    }

    private static final Direction[] ALL_SIDES = {Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, null};

    private static ChunkSectionLayer layerOf(BakedQuad q) {
        TextureAtlasSprite sprite = q.materialInfo().sprite();
        return sprite == null ? ChunkSectionLayer.SOLID : ChunkSectionLayer.byTransparency(sprite.contents().transparency());
    }

    private static RenderType renderTypeOf(ChunkSectionLayer layer) {
        return switch (layer) {
            case CUTOUT -> RenderTypes.cutoutMovingBlock();
            case TRANSLUCENT -> RenderTypes.translucentMovingBlock();
            default -> RenderTypes.solidMovingBlock();
        };
    }

    private record From26(BlockStateModel model) implements ModelsBakedModel {
        @Override
        public List<ModelsBakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
            return getQuads(state, side, random, ModelData.EMPTY, null);
        }

        @Override
        public List<ModelsBakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType renderType) {
            // As in ModelsSimpleBakedModel, only block draws filter by terrain layer.
            ChunkSectionLayer wanted = state == null ? null : ModelsRenderTypes.layer(renderType);
            List<BlockStateModelPart> parts = new ArrayList<>();
            model.collectParts(random != null ? random : RandomSource.create(42L), parts);
            List<ModelsBakedQuad> out = new ArrayList<>();
            for (BlockStateModelPart part : parts) {
                for (BakedQuad q : part.getQuads(side)) {
                    if (wanted != null && layerOf(q) != wanted) continue;
                    out.add(fromVanilla(q));
                }
            }
            return out;
        }

        @Override
        public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
            List<BlockStateModelPart> parts = new ArrayList<>();
            model.collectParts(random != null ? random : RandomSource.create(42L), parts);
            Set<RenderType> types = new LinkedHashSet<>();
            for (BlockStateModelPart part : parts) {
                for (Direction side : ALL_SIDES) {
                    for (BakedQuad q : part.getQuads(side)) types.add(renderTypeOf(layerOf(q)));
                }
            }
            return types.isEmpty() ? ChunkRenderTypeSet.of(RenderTypes.solidMovingBlock()) : ChunkRenderTypeSet.of(types);
        }

        @Override
        public boolean useAmbientOcclusion() {
            List<BlockStateModelPart> parts = new ArrayList<>();
            model.collectParts(RandomSource.create(42L), parts);
            return parts.isEmpty() || parts.getFirst().useAmbientOcclusion();
        }

        @Override
        public boolean isGui3d() {
            return true;
        }

        @Override
        public boolean usesBlockLight() {
            return true;
        }

        @Override
        public boolean isCustomRenderer() {
            return false;
        }

        @Override
        public TextureAtlasSprite getParticleIcon() {
            return model.particleMaterial().sprite();
        }

        @Override
        public ItemTransforms getTransforms() {
            return ItemTransforms.NO_TRANSFORMS;
        }

        @Override
        public ModelsItemOverrides getOverrides() {
            return ModelsItemOverrides.EMPTY;
        }
    }
}
