// Parts of this file follow Minecraft Forge (LGPL-2.1-only), Copyright (c) Forge Development LLC and contributors.
// Changed for UniversalCraft; see THIRD-PARTY.md.
package net.minecraftforge.client.model.geometry;

import com.mojang.math.Transformation;
import dev.universalcraft.shim.ModelsBakedModel;
import dev.universalcraft.shim.ModelsBlockModel;
import dev.universalcraft.shim.ModelsItemOverrides;
import dev.universalcraft.shim.ModelsModelBaker;
import dev.universalcraft.shim.ModelsModelState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Forge's baking context of a model file: Forge's extra keys of the file ("loader", "transform", "render_type",
 * "visibility"), each falling back to the parent's when the file leaves it out.
 */
public class BlockGeometryBakingContext implements IGeometryBakingContext {
    public final ModelsBlockModel owner;
    public final VisibilityData visibilityData = new VisibilityData();
    private IUnbakedGeometry<?> customGeometry;
    private Transformation rootTransform;
    private Identifier renderTypeHint;
    private boolean gui3d = true;

    public BlockGeometryBakingContext(ModelsBlockModel owner) {
        this.owner = owner;
    }

    @Override
    public String getModelName() {
        return owner.name;
    }

    public boolean hasCustomGeometry() {
        return getCustomGeometry() != null;
    }

    public IUnbakedGeometry<?> getCustomGeometry() {
        return owner.parent != null && customGeometry == null ? owner.parent.customData.getCustomGeometry() : customGeometry;
    }

    public void setCustomGeometry(IUnbakedGeometry<?> geometry) {
        customGeometry = geometry;
    }

    @Override
    public boolean hasMaterial(String name) {
        return owner.hasTexture(name);
    }

    @Override
    public SpriteId getMaterial(String name) {
        return owner.getMaterial(name);
    }

    @Override
    public boolean isGui3d() {
        return gui3d;
    }

    public void setGui3d(boolean gui3d) {
        this.gui3d = gui3d;
    }

    @Override
    public boolean useBlockLight() {
        return owner.getGuiLight().lightLikeBlock();
    }

    @Override
    public boolean useAmbientOcclusion() {
        return owner.hasAmbientOcclusion();
    }

    @Override
    public ItemTransforms getTransforms() {
        return owner.getTransforms();
    }

    @Override
    public Transformation getRootTransform() {
        if (rootTransform != null) return rootTransform;
        return owner.parent != null ? owner.parent.customData.getRootTransform() : Transformation.IDENTITY;
    }

    public void setRootTransform(Transformation transform) {
        rootTransform = transform;
    }

    @Override
    public Identifier getRenderTypeHint() {
        if (renderTypeHint != null) return renderTypeHint;
        return owner.parent != null ? owner.parent.customData.getRenderTypeHint() : null;
    }

    public void setRenderTypeHint(Identifier hint) {
        renderTypeHint = hint;
    }

    @Override
    public boolean isComponentVisible(String part, boolean fallback) {
        return owner.parent != null && !visibilityData.hasCustomVisibility(part)
                ? owner.parent.customData.isComponentVisible(part, fallback) : visibilityData.isVisible(part, fallback);
    }

    public ModelsBakedModel bake(ModelsModelBaker baker, Function<SpriteId, TextureAtlasSprite> spriteGetter, ModelsModelState state,
                                 ModelsItemOverrides overrides, Identifier location) {
        IUnbakedGeometry<?> geometry = getCustomGeometry();
        if (geometry == null) throw new IllegalStateException("Can not use custom baking without custom geometry");
        return geometry.bake(this, baker, spriteGetter, state, overrides, location);
    }

    public void copyFrom(BlockGeometryBakingContext other) {
        customGeometry = other.customGeometry;
        rootTransform = other.rootTransform;
        visibilityData.copyFrom(other.visibilityData);
        renderTypeHint = other.renderTypeHint;
        gui3d = other.gui3d;
    }

    public static class VisibilityData {
        private final Map<String, Boolean> data = new HashMap<>();

        public boolean hasCustomVisibility(String part) {
            return data.containsKey(part);
        }

        public boolean isVisible(String part, boolean fallback) {
            return data.getOrDefault(part, fallback);
        }

        public void setVisibilityState(String partName, boolean type) {
            data.put(partName, type);
        }

        public void copyFrom(VisibilityData other) {
            data.clear();
            data.putAll(other.data);
        }
    }
}
