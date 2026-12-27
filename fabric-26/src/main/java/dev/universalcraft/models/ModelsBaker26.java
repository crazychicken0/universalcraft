package dev.universalcraft.models;

import dev.universalcraft.shim.ModelsBakedModel;
import dev.universalcraft.shim.ModelsModelBaker;
import dev.universalcraft.shim.ModelsModelState;
import dev.universalcraft.shim.ModelsShims;
import dev.universalcraft.shim.ModelsUnbakedModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;

import java.util.function.Function;

/**
 * The old model baker over 26.4's: models are those read by {@link ModelsLegacyModels}, sprites come from 26.4's
 * material baker. That baker looks a texture up by name in the item atlas, then the block atlas, wherever an old model
 * placed it: before 1.21.4 there was one atlas for both.
 */
public final class ModelsBaker26 implements ModelsModelBaker {
    private final ModelBaker baker;
    private final ModelDebugName name;
    private final Function<SpriteId, TextureAtlasSprite> sprites;

    public ModelsBaker26(ModelBaker baker, ModelDebugName name) {
        this.baker = baker;
        this.name = name;
        sprites = id -> baker.materials().get(new Material(id.texture()), name).sprite();
    }

    @Override
    public ModelsUnbakedModel getModel(Identifier location) {
        ModelsUnbakedModel m = ModelsLegacyModels.resolved(location);
        return m != null ? m : ModelsLegacyModels.resolved(ModelsShims.MISSING_MODEL);
    }

    @Override
    public ModelsBakedModel bake(Identifier location, ModelsModelState state) {
        return bake(location, state, sprites);
    }

    @Override
    public ModelsBakedModel bake(Identifier location, ModelsModelState state, Function<SpriteId, TextureAtlasSprite> sprites) {
        return getModel(location).bake(this, sprites, state, location);
    }

    @Override
    public Function<SpriteId, TextureAtlasSprite> getModelTextureGetter() {
        return sprites;
    }

    ModelBaker baker() {
        return baker;
    }
}
