// Parts of this file follow Minecraft Forge (LGPL-2.1-only), Copyright (c) Forge Development LLC and contributors.
// Changed for UniversalCraft; see THIRD-PARTY.md.
package net.minecraftforge.client.model;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.math.Transformation;
import dev.universalcraft.shim.ModelsBakedModel;
import dev.universalcraft.shim.ModelsBakedQuad;
import dev.universalcraft.shim.ModelsBlockModel;
import dev.universalcraft.shim.ModelsItemOverrides;
import dev.universalcraft.shim.ModelsModelBaker;
import dev.universalcraft.shim.ModelsModelState;
import dev.universalcraft.shim.ModelsUnbakedModel;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.ChunkRenderTypeSet;
import net.minecraftforge.client.RenderTypeGroup;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;
import net.minecraftforge.client.model.geometry.IGeometryBakingContext;
import net.minecraftforge.client.model.geometry.IGeometryLoader;
import net.minecraftforge.client.model.geometry.IUnbakedGeometry;

import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

/** Forge's model made of named child models ("forge:composite"), each baked on its own. */
public class CompositeModel implements IUnbakedGeometry<CompositeModel> {
    private final Map<String, ModelsBlockModel> children;
    private final List<String> itemPasses;

    public CompositeModel(Map<String, ModelsBlockModel> children, List<String> itemPasses) {
        this.children = children;
        this.itemPasses = itemPasses;
    }

    @Override
    public ModelsBakedModel bake(IGeometryBakingContext context, ModelsModelBaker baker, Function<SpriteId, TextureAtlasSprite> sprites,
                                 ModelsModelState state, ModelsItemOverrides overrides, Identifier location) {
        TextureAtlasSprite particle = sprites.apply(context.getMaterial("particle"));
        Transformation root = context.getRootTransform();
        if (!root.equals(Transformation.IDENTITY)) state = new SimpleModelState(state.transformation().compose(root), state.isUvLocked());
        Map<String, ModelsBakedModel> parts = new LinkedHashMap<>();
        for (Map.Entry<String, ModelsBlockModel> e : children.entrySet()) {
            if (!context.isComponentVisible(e.getKey(), true)) continue;
            ModelsBlockModel model = e.getValue();
            parts.put(e.getKey(), model.bake(baker, model, sprites, state, location, true));
        }
        List<ModelsBakedModel> passes = new ArrayList<>();
        for (String name : itemPasses) {
            ModelsBakedModel m = parts.get(name);
            if (m == null) throw new IllegalStateException("Specified \"" + name + "\" in \"item_render_order\", but that is not a child of this model.");
            passes.add(m);
        }
        return new Baked(context.isGui3d(), context.useBlockLight(), context.useAmbientOcclusion(), particle, context.getTransforms(), overrides, parts, passes);
    }

    @Override
    public void resolveParents(Function<Identifier, ModelsUnbakedModel> models, IGeometryBakingContext context) {
        children.values().forEach(child -> child.resolveParents(models));
    }

    @Override
    public Set<String> getConfigurableComponentNames() {
        return children.keySet();
    }

    public static class Baked implements ModelsBakedModel {
        private final boolean isAmbientOcclusion, isGui3d, isSideLit;
        private final TextureAtlasSprite particle;
        private final ModelsItemOverrides overrides;
        private final ItemTransforms transforms;
        private final Map<String, ModelsBakedModel> children;
        private final List<ModelsBakedModel> itemPasses;

        public Baked(boolean isGui3d, boolean isSideLit, boolean isAmbientOcclusion, TextureAtlasSprite particle, ItemTransforms transforms,
                     ModelsItemOverrides overrides, Map<String, ModelsBakedModel> children, List<ModelsBakedModel> itemPasses) {
            this.children = children;
            this.isAmbientOcclusion = isAmbientOcclusion;
            this.isGui3d = isGui3d;
            this.isSideLit = isSideLit;
            this.particle = particle;
            this.overrides = overrides;
            this.transforms = transforms;
            this.itemPasses = itemPasses;
        }

        @Override
        public List<ModelsBakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
            return getQuads(state, side, random, ModelData.EMPTY, null);
        }

        @Override
        public List<ModelsBakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType renderType) {
            List<ModelsBakedQuad> quads = new ArrayList<>();
            for (Map.Entry<String, ModelsBakedModel> e : children.entrySet()) {
                if (renderType == null || state != null && e.getValue().getRenderTypes(state, random, data).contains(renderType)) {
                    quads.addAll(e.getValue().getQuads(state, side, random, Data.resolve(data, e.getKey()), renderType));
                }
            }
            return quads;
        }

        @Override
        public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
            Data.Builder builder = Data.builder();
            for (Map.Entry<String, ModelsBakedModel> e : children.entrySet()) {
                builder.with(e.getKey(), e.getValue().getModelData(level, pos, state, Data.resolve(data, e.getKey())));
            }
            return data.derive().with(Data.PROPERTY, builder.build()).build();
        }

        @Override
        public boolean useAmbientOcclusion() {
            return isAmbientOcclusion;
        }

        @Override
        public boolean isGui3d() {
            return isGui3d;
        }

        @Override
        public boolean usesBlockLight() {
            return isSideLit;
        }

        @Override
        public boolean isCustomRenderer() {
            return false;
        }

        @Override
        public TextureAtlasSprite getParticleIcon() {
            return particle;
        }

        @Override
        public ModelsItemOverrides getOverrides() {
            return overrides;
        }

        @Override
        public ItemTransforms getTransforms() {
            return transforms;
        }

        @Override
        public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
            List<ChunkRenderTypeSet> sets = new ArrayList<>();
            for (ModelsBakedModel child : children.values()) sets.add(child.getRenderTypes(state, random, data));
            return ChunkRenderTypeSet.union(sets);
        }

        @Override
        public List<ModelsBakedModel> getRenderPasses(ItemStack stack, boolean fabulous) {
            return itemPasses;
        }

        public ModelsBakedModel getPart(String name) {
            return children.get(name);
        }

        public static Builder builder(IGeometryBakingContext owner, TextureAtlasSprite particle, ModelsItemOverrides overrides, ItemTransforms transforms) {
            return builder(owner.useAmbientOcclusion(), owner.isGui3d(), owner.useBlockLight(), particle, overrides, transforms);
        }

        public static Builder builder(boolean isAmbientOcclusion, boolean isGui3d, boolean isSideLit, TextureAtlasSprite particle,
                                      ModelsItemOverrides overrides, ItemTransforms transforms) {
            return new Builder(isAmbientOcclusion, isGui3d, isSideLit, particle, overrides, transforms);
        }

        public static class Builder {
            private final boolean isAmbientOcclusion, isGui3d, isSideLit;
            private final List<ModelsBakedModel> children = new ArrayList<>();
            private final List<ModelsBakedQuad> quads = new ArrayList<>();
            private final ModelsItemOverrides overrides;
            private final ItemTransforms transforms;
            private TextureAtlasSprite particle;
            private RenderTypeGroup lastRenderTypes = RenderTypeGroup.EMPTY;

            private Builder(boolean isAmbientOcclusion, boolean isGui3d, boolean isSideLit, TextureAtlasSprite particle, ModelsItemOverrides overrides,
                            ItemTransforms transforms) {
                this.isAmbientOcclusion = isAmbientOcclusion;
                this.isGui3d = isGui3d;
                this.isSideLit = isSideLit;
                this.particle = particle;
                this.overrides = overrides;
                this.transforms = transforms;
            }

            public void addLayer(ModelsBakedModel model) {
                flushQuads(null);
                children.add(model);
            }

            private void addLayer(RenderTypeGroup renderTypes, List<ModelsBakedQuad> quads) {
                IModelBuilder<?> builder = IModelBuilder.of(isAmbientOcclusion, isSideLit, isGui3d, transforms, overrides, particle, renderTypes);
                quads.forEach(builder::addUnculledFace);
                children.add(builder.build());
            }

            private void flushQuads(RenderTypeGroup renderTypes) {
                if (!Objects.equals(renderTypes, lastRenderTypes)) {
                    if (!quads.isEmpty()) {
                        addLayer(lastRenderTypes, quads);
                        quads.clear();
                    }
                    lastRenderTypes = renderTypes;
                }
            }

            public Builder setParticle(TextureAtlasSprite particleIcon) {
                particle = particleIcon;
                return this;
            }

            public Builder addQuads(RenderTypeGroup renderTypes, ModelsBakedQuad... quadsToAdd) {
                flushQuads(renderTypes);
                java.util.Collections.addAll(quads, quadsToAdd);
                return this;
            }

            public Builder addQuads(RenderTypeGroup renderTypes, Collection<ModelsBakedQuad> quadsToAdd) {
                flushQuads(renderTypes);
                quads.addAll(quadsToAdd);
                return this;
            }

            public ModelsBakedModel build() {
                if (!quads.isEmpty()) addLayer(lastRenderTypes, quads);
                Map<String, ModelsBakedModel> named = new LinkedHashMap<>();
                List<ModelsBakedModel> passes = new ArrayList<>();
                int i = 0;
                for (ModelsBakedModel model : children) {
                    named.put("model_" + i++, model);
                    passes.add(model);
                }
                return new Baked(isGui3d, isSideLit, isAmbientOcclusion, particle, transforms, overrides, named, passes);
            }
        }
    }

    /** The model data of each child, by name. */
    public static final class Data {
        public static final ModelProperty<Data> PROPERTY = new ModelProperty<>();
        private final Map<String, ModelData> partData;

        private Data(Map<String, ModelData> partData) {
            this.partData = partData;
        }

        public ModelData get(String name) {
            return partData.getOrDefault(name, ModelData.EMPTY);
        }

        public static ModelData resolve(ModelData data, String name) {
            Data own = data.get(PROPERTY);
            return own == null ? data : own.get(name);
        }

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {
            private final Map<String, ModelData> parts = new IdentityHashMap<>();

            public Builder with(String name, ModelData data) {
                parts.put(name, data);
                return this;
            }

            public Data build() {
                return new Data(new java.util.HashMap<>(parts));
            }
        }
    }

    /** Reads "children" (or the older "parts") and "item_render_order". */
    public static final class Loader implements IGeometryLoader<CompositeModel> {
        public static final Loader INSTANCE = new Loader();

        private Loader() {
        }

        @Override
        public CompositeModel read(JsonObject json, JsonDeserializationContext context) throws JsonParseException {
            List<String> itemPasses = new ArrayList<>();
            Map<String, ModelsBlockModel> children = new LinkedHashMap<>();
            readChildren(json, "children", context, children, itemPasses);
            readChildren(json, "parts", context, children, itemPasses);
            if (children.isEmpty()) throw new JsonParseException("Composite model requires a \"children\" element with at least one element.");
            if (json.has("item_render_order")) {
                itemPasses.clear();
                for (JsonElement e : json.getAsJsonArray("item_render_order")) {
                    String name = e.getAsString();
                    if (!children.containsKey(name)) throw new JsonParseException("Specified \"" + name + "\" in \"item_render_order\", but that is not a child of this model.");
                    itemPasses.add(name);
                }
            }
            return new CompositeModel(children, List.copyOf(itemPasses));
        }

        private static void readChildren(JsonObject json, String name, JsonDeserializationContext context, Map<String, ModelsBlockModel> children, List<String> passes) {
            if (!json.has(name)) return;
            for (Map.Entry<String, JsonElement> e : json.getAsJsonObject(name).entrySet()) {
                children.put(e.getKey(), context.deserialize(e.getValue(), ModelsBlockModel.class));
                passes.add(e.getKey());
            }
        }
    }
}
