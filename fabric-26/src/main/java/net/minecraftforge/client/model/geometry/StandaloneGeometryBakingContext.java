package net.minecraftforge.client.model.geometry;

import com.mojang.math.Transformation;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;

import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;

/** Forge's baking context that stands on its own, for models baked by code. */
public class StandaloneGeometryBakingContext implements IGeometryBakingContext {
    public static final Identifier LOCATION = Identifier.fromNamespaceAndPath("forge", "standalone");
    public static final StandaloneGeometryBakingContext INSTANCE = builder().build(LOCATION);

    private final Identifier modelName;
    private final Predicate<String> materialCheck;
    private final Function<String, SpriteId> materialLookup;
    private final boolean isGui3d, useBlockLight, useAmbientOcclusion;
    private final ItemTransforms transforms;
    private final Transformation rootTransform;
    private final Identifier renderTypeHint;
    private final BiPredicate<String, Boolean> visibilityTest;

    private StandaloneGeometryBakingContext(Identifier modelName, Predicate<String> materialCheck, Function<String, SpriteId> materialLookup,
                                            boolean isGui3d, boolean useBlockLight, boolean useAmbientOcclusion, ItemTransforms transforms,
                                            Transformation rootTransform, Identifier renderTypeHint, BiPredicate<String, Boolean> visibilityTest) {
        this.modelName = modelName;
        this.materialCheck = materialCheck;
        this.materialLookup = materialLookup;
        this.isGui3d = isGui3d;
        this.useBlockLight = useBlockLight;
        this.useAmbientOcclusion = useAmbientOcclusion;
        this.transforms = transforms;
        this.rootTransform = rootTransform;
        this.renderTypeHint = renderTypeHint;
        this.visibilityTest = visibilityTest;
    }

    @Override
    public String getModelName() {
        return modelName.toString();
    }

    @Override
    public boolean hasMaterial(String name) {
        return materialCheck.test(name);
    }

    @Override
    public SpriteId getMaterial(String name) {
        return materialLookup.apply(name);
    }

    @Override
    public boolean isGui3d() {
        return isGui3d;
    }

    @Override
    public boolean useBlockLight() {
        return useBlockLight;
    }

    @Override
    public boolean useAmbientOcclusion() {
        return useAmbientOcclusion;
    }

    @Override
    public ItemTransforms getTransforms() {
        return transforms;
    }

    @Override
    public Transformation getRootTransform() {
        return rootTransform;
    }

    @Override
    public Identifier getRenderTypeHint() {
        return renderTypeHint;
    }

    @Override
    public boolean isComponentVisible(String component, boolean fallback) {
        return visibilityTest.test(component, fallback);
    }

    public static Builder builder() {
        return new Builder();
    }

    public static Builder builder(IGeometryBakingContext parent) {
        return new Builder(parent);
    }

    public static final class Builder {
        private static final SpriteId NO_MATERIAL = new SpriteId(TextureAtlas.LOCATION_BLOCKS, MissingTextureAtlasSprite.getLocation());
        private Predicate<String> materialCheck = $ -> false;
        private Function<String, SpriteId> materialLookup = $ -> NO_MATERIAL;
        private boolean isGui3d = true, useBlockLight = true, useAmbientOcclusion = true;
        private ItemTransforms transforms = ItemTransforms.NO_TRANSFORMS;
        private Transformation rootTransform = Transformation.IDENTITY;
        private Identifier renderTypeHint;
        private BiPredicate<String, Boolean> visibilityTest = (c, def) -> def;

        private Builder() {
        }

        private Builder(IGeometryBakingContext parent) {
            materialCheck = parent::hasMaterial;
            materialLookup = parent::getMaterial;
            isGui3d = parent.isGui3d();
            useBlockLight = parent.useBlockLight();
            useAmbientOcclusion = parent.useAmbientOcclusion();
            transforms = parent.getTransforms();
            rootTransform = parent.getRootTransform();
            renderTypeHint = parent.getRenderTypeHint();
            visibilityTest = parent::isComponentVisible;
        }

        public Builder withMaterials(java.util.Map<String, SpriteId> materials) {
            materialCheck = materials::containsKey;
            materialLookup = name -> materials.getOrDefault(name, NO_MATERIAL);
            return this;
        }

        public Builder withMaterial(String name, SpriteId material) {
            Predicate<String> check = materialCheck;
            Function<String, SpriteId> lookup = materialLookup;
            materialCheck = n -> n.equals(name) || check.test(n);
            materialLookup = n -> n.equals(name) ? material : lookup.apply(n);
            return this;
        }

        public Builder withGui3d(boolean gui3d) {
            isGui3d = gui3d;
            return this;
        }

        public Builder withUseBlockLight(boolean blockLight) {
            useBlockLight = blockLight;
            return this;
        }

        public Builder withUseAmbientOcclusion(boolean ao) {
            useAmbientOcclusion = ao;
            return this;
        }

        public Builder withTransforms(ItemTransforms t) {
            transforms = t;
            return this;
        }

        public Builder withRootTransform(Transformation t) {
            rootTransform = t;
            return this;
        }

        public Builder withRenderTypeHint(Identifier hint) {
            renderTypeHint = hint;
            return this;
        }

        public Builder withVisibleComponents(it.unimi.dsi.fastutil.objects.Object2BooleanMap<String> parts) {
            visibilityTest = (c, def) -> parts.getOrDefault(c, def.booleanValue());
            return this;
        }

        public StandaloneGeometryBakingContext build(Identifier modelName) {
            return new StandaloneGeometryBakingContext(modelName, materialCheck, materialLookup, isGui3d, useBlockLight, useAmbientOcclusion,
                    transforms, rootTransform, renderTypeHint, visibilityTest);
        }
    }
}
