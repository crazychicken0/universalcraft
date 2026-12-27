package net.minecraftforge.client.model;

import dev.universalcraft.shim.ModelsBakedModel;
import dev.universalcraft.shim.ModelsBakedQuad;
import dev.universalcraft.shim.ModelsItemOverrides;
import dev.universalcraft.shim.ModelsSimpleBakedModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.core.Direction;
import net.minecraftforge.client.RenderTypeGroup;

/** Forge's builder of a model of fixed quads. */
public interface IModelBuilder<T extends IModelBuilder<T>> {
    static IModelBuilder<?> of(boolean hasAmbientOcclusion, boolean usesBlockLight, boolean isGui3d, ItemTransforms transforms,
                               ModelsItemOverrides overrides, TextureAtlasSprite particle, RenderTypeGroup renderTypes) {
        return new Simple(new ModelsSimpleBakedModel.Builder(hasAmbientOcclusion, usesBlockLight, isGui3d, transforms, overrides).particle(particle), renderTypes);
    }

    static IModelBuilder<?> collecting(java.util.List<ModelsBakedQuad> quads) {
        return new Collecting(quads);
    }

    T addCulledFace(Direction facing, ModelsBakedQuad quad);

    T addUnculledFace(ModelsBakedQuad quad);

    ModelsBakedModel build();

    class Simple implements IModelBuilder<Simple> {
        private final ModelsSimpleBakedModel.Builder builder;
        private final RenderTypeGroup renderTypes;

        private Simple(ModelsSimpleBakedModel.Builder builder, RenderTypeGroup renderTypes) {
            this.builder = builder;
            this.renderTypes = renderTypes;
        }

        @Override
        public Simple addCulledFace(Direction facing, ModelsBakedQuad quad) {
            builder.addCulledFace(facing, quad);
            return this;
        }

        @Override
        public Simple addUnculledFace(ModelsBakedQuad quad) {
            builder.addUnculledFace(quad);
            return this;
        }

        @Override
        public ModelsBakedModel build() {
            return builder.build(renderTypes);
        }
    }

    class Collecting implements IModelBuilder<Collecting> {
        private final java.util.List<ModelsBakedQuad> quads;

        private Collecting(java.util.List<ModelsBakedQuad> quads) {
            this.quads = quads;
        }

        @Override
        public Collecting addCulledFace(Direction facing, ModelsBakedQuad quad) {
            quads.add(quad);
            return this;
        }

        @Override
        public Collecting addUnculledFace(ModelsBakedQuad quad) {
            quads.add(quad);
            return this;
        }

        @Override
        public ModelsBakedModel build() {
            return null;
        }
    }
}
