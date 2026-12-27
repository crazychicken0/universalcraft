package dev.universalcraft.shim;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;

import java.util.Collection;
import java.util.function.Function;

/** UnbakedModel of mods made before 1.21.2: a model as read, whose parents are found before it is baked. */
public interface ModelsUnbakedModel {
    Collection<Identifier> getDependencies();

    void resolveParents(Function<Identifier, ModelsUnbakedModel> models);

    ModelsBakedModel bake(ModelsModelBaker baker, Function<SpriteId, TextureAtlasSprite> sprites, ModelsModelState state, Identifier location);
}
