package dev.universalcraft.shim;

import dev.universalcraft.models.ModelsRenderTypes;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.ChunkRenderTypeSet;
import net.minecraftforge.client.RenderTypeGroup;
import net.minecraftforge.client.model.data.ModelData;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** SimpleBakedModel of mods made before 1.21.2, with Forge's render types: fixed quads, culled by side. */
public class ModelsSimpleBakedModel implements ModelsBakedModel {
    protected final List<ModelsBakedQuad> unculledFaces;
    protected final Map<Direction, List<ModelsBakedQuad>> culledFaces;
    protected final boolean hasAmbientOcclusion;
    protected final boolean isGui3d;
    protected final boolean usesBlockLight;
    protected final TextureAtlasSprite particleIcon;
    protected final ItemTransforms transforms;
    protected final ModelsItemOverrides overrides;
    protected final ChunkRenderTypeSet blockRenderTypes;
    protected final List<RenderType> itemRenderTypes, fabulousItemRenderTypes;

    public ModelsSimpleBakedModel(List<ModelsBakedQuad> unculled, Map<Direction, List<ModelsBakedQuad>> culled, boolean ambientOcclusion,
                                  boolean usesBlockLight, boolean gui3d, TextureAtlasSprite particle, ItemTransforms transforms, ModelsItemOverrides overrides) {
        this(unculled, culled, ambientOcclusion, usesBlockLight, gui3d, particle, transforms, overrides, RenderTypeGroup.EMPTY);
    }

    /** Forge's constructor, with the render types of a RenderTypeGroup. */
    public ModelsSimpleBakedModel(List<ModelsBakedQuad> unculled, Map<Direction, List<ModelsBakedQuad>> culled, boolean ambientOcclusion,
                                  boolean usesBlockLight, boolean gui3d, TextureAtlasSprite particle, ItemTransforms transforms, ModelsItemOverrides overrides,
                                  RenderTypeGroup renderTypes) {
        unculledFaces = unculled;
        culledFaces = culled;
        hasAmbientOcclusion = ambientOcclusion;
        this.usesBlockLight = usesBlockLight;
        isGui3d = gui3d;
        particleIcon = particle;
        this.transforms = transforms;
        this.overrides = overrides;
        blockRenderTypes = renderTypes.isEmpty() ? null : ChunkRenderTypeSet.of(renderTypes.block());
        itemRenderTypes = renderTypes.isEmpty() ? null : List.of(renderTypes.entity());
        fabulousItemRenderTypes = renderTypes.isEmpty() ? null : List.of(renderTypes.entityFabulous());
    }

    @Override
    public List<ModelsBakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
        return side == null ? unculledFaces : culledFaces.getOrDefault(side, List.of());
    }

    @Override
    public List<ModelsBakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType renderType) {
        List<ModelsBakedQuad> list = getQuads(state, side, random);
        // Forge passes a null state for items. Their render type selects a sheet for the whole pass,
        // which may blend even when every sprite on it is opaque or cutout (e.g. Mantle tool parts).
        if (state == null || list.isEmpty()) return list;
        // A composite can use different areas of the same sprite for solid and translucent parts.
        // Only infer the layer from the whole sprite when the model left it unspecified.
        if (blockRenderTypes != null && renderType != null) return blockRenderTypes.contains(renderType) ? list : List.of();
        ChunkSectionLayer wanted = ModelsRenderTypes.layer(renderType);
        if (wanted == null) return list;
        List<ModelsBakedQuad> out = new ArrayList<>();
        for (ModelsBakedQuad q : list) {
            if (layerOf(q) == wanted) out.add(q);
        }
        return out;
    }

    private static ChunkSectionLayer layerOf(ModelsBakedQuad q) {
        TextureAtlasSprite sprite = q.getSprite();
        return sprite == null ? ChunkSectionLayer.SOLID : ChunkSectionLayer.byTransparency(sprite.contents().transparency());
    }

    private static RenderType renderTypeOf(ChunkSectionLayer layer) {
        return switch (layer) {
            case CUTOUT -> RenderTypes.cutoutMovingBlock();
            case TRANSLUCENT -> RenderTypes.translucentMovingBlock();
            default -> RenderTypes.solidMovingBlock();
        };
    }

    private ChunkRenderTypeSet computeBlockRenderTypes() {
        Set<RenderType> types = new LinkedHashSet<>();
        for (ModelsBakedQuad q : unculledFaces) types.add(renderTypeOf(layerOf(q)));
        for (List<ModelsBakedQuad> list : culledFaces.values()) {
            for (ModelsBakedQuad q : list) types.add(renderTypeOf(layerOf(q)));
        }
        return types.isEmpty() ? ChunkRenderTypeSet.of(RenderTypes.solidMovingBlock()) : ChunkRenderTypeSet.of(types);
    }

    @Override
    public boolean useAmbientOcclusion() {
        return hasAmbientOcclusion;
    }

    @Override
    public boolean isGui3d() {
        return isGui3d;
    }

    @Override
    public boolean usesBlockLight() {
        return usesBlockLight;
    }

    @Override
    public boolean isCustomRenderer() {
        return false;
    }

    @Override
    public TextureAtlasSprite getParticleIcon() {
        return particleIcon;
    }

    @Override
    public ItemTransforms getTransforms() {
        return transforms;
    }

    @Override
    public ModelsItemOverrides getOverrides() {
        return overrides;
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
        return blockRenderTypes != null ? blockRenderTypes : computeBlockRenderTypes();
    }

    @Override
    public List<RenderType> getRenderTypes(ItemStack stack, boolean fabulous) {
        if (itemRenderTypes == null) return ModelsBakedModel.super.getRenderTypes(stack, fabulous);
        return fabulous ? fabulousItemRenderTypes : itemRenderTypes;
    }

    public static class Builder {
        private final List<ModelsBakedQuad> unculledFaces = new ArrayList<>();
        private final Map<Direction, List<ModelsBakedQuad>> culledFaces = new EnumMap<>(Direction.class);
        private final ModelsItemOverrides overrides;
        private final boolean hasAmbientOcclusion;
        private TextureAtlasSprite particleIcon;
        private final boolean usesBlockLight;
        private final boolean isGui3d;
        private final ItemTransforms transforms;

        public Builder(ModelsBlockModel model, ModelsItemOverrides overrides, boolean gui3d) {
            this(model.hasAmbientOcclusion(), model.getGuiLight().lightLikeBlock(), gui3d, model.getTransforms(), overrides);
        }

        public Builder(boolean ambientOcclusion, boolean usesBlockLight, boolean gui3d, ItemTransforms transforms, ModelsItemOverrides overrides) {
            for (Direction d : Direction.values()) culledFaces.put(d, new ArrayList<>());
            this.overrides = overrides;
            hasAmbientOcclusion = ambientOcclusion;
            this.usesBlockLight = usesBlockLight;
            isGui3d = gui3d;
            this.transforms = transforms;
        }

        public Builder addCulledFace(Direction side, ModelsBakedQuad quad) {
            culledFaces.get(side).add(quad);
            return this;
        }

        public Builder addUnculledFace(ModelsBakedQuad quad) {
            unculledFaces.add(quad);
            return this;
        }

        public Builder particle(TextureAtlasSprite sprite) {
            particleIcon = sprite;
            return this;
        }

        /** Gone before 1.20.1 in all but name: it marked a builtin model. */
        public Builder item() {
            return this;
        }

        public ModelsBakedModel build() {
            return build(RenderTypeGroup.EMPTY);
        }

        /** Forge's: the model draws in the group's render types. */
        public ModelsBakedModel build(RenderTypeGroup renderTypes) {
            if (particleIcon == null) throw new RuntimeException("Missing particle!");
            return new ModelsSimpleBakedModel(unculledFaces, culledFaces, hasAmbientOcclusion, usesBlockLight, isGui3d, particleIcon, transforms, overrides, renderTypes);
        }
    }
}
