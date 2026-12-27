package net.minecraftforge.client.model.geometry;

import dev.universalcraft.shim.ModelsBakedModel;
import dev.universalcraft.shim.ModelsItemOverrides;
import dev.universalcraft.shim.ModelsModelBaker;
import dev.universalcraft.shim.ModelsModelState;
import dev.universalcraft.shim.ModelsUnbakedModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;

import java.util.Set;
import java.util.function.Function;

/** Forge's custom model geometry, read by an {@link IGeometryLoader} and baked into a model. */
public interface IUnbakedGeometry<T extends IUnbakedGeometry<T>> {
    ModelsBakedModel bake(IGeometryBakingContext context, ModelsModelBaker baker, Function<SpriteId, TextureAtlasSprite> spriteGetter,
                          ModelsModelState modelState, ModelsItemOverrides overrides, Identifier modelLocation);

    default void resolveParents(Function<Identifier, ModelsUnbakedModel> modelGetter, IGeometryBakingContext context) {
    }

    default Set<String> getConfigurableComponentNames() {
        return Set.of();
    }
}
