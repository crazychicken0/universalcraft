package dev.universalcraft.shim;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;

import java.util.function.Function;

/**
 * ModelBaker of mods made before 1.21.2, with Forge's additions: other models by name, and their baking. The one mods
 * are handed is {@link dev.universalcraft.models.ModelsBaker26}, over 26.4's baker.
 */
public interface ModelsModelBaker {
    ModelsUnbakedModel getModel(Identifier location);

    ModelsBakedModel bake(Identifier location, ModelsModelState state);

    ModelsBakedModel bake(Identifier location, ModelsModelState state, Function<SpriteId, TextureAtlasSprite> sprites);

    Function<SpriteId, TextureAtlasSprite> getModelTextureGetter();
}
