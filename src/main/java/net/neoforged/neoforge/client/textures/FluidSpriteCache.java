package net.neoforged.neoforge.client.textures;

import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandler;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.material.FluidState;

/**
 * NeoForge's lookup of fluid sprites in the block atlas, from its signatures. The sprites of a fluid come from its
 * Fabric render handler, as in {@code IClientFluidTypeExtensions}: still, flowing and, if it has one, overlay.
 */
public final class FluidSpriteCache {
    private FluidSpriteCache() {}

    public static TextureAtlasSprite[] getFluidSprites(BlockAndTintGetter getter, BlockPos pos, FluidState state) {
        FluidRenderHandler handler = FluidRenderHandlerRegistry.INSTANCE.get(state.getType());
        TextureAtlasSprite[] found = handler == null ? null : handler.getFluidSprites(getter, pos, state);
        TextureAtlasSprite missing = getSprite(net.minecraft.client.renderer.texture.MissingTextureAtlasSprite.getLocation());
        TextureAtlasSprite[] out = {missing, missing, null};
        if (found != null) for (int i = 0; i < Math.min(3, found.length); i++) if (found[i] != null) out[i] = found[i];
        return out;
    }

    public static TextureAtlasSprite getSprite(ResourceLocation texture) {
        return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(TextureAtlas.LOCATION_BLOCKS).getSprite(texture);
    }

    /** NeoForge cleared its cache here; this one keeps none, the atlas answers each time. */
    public static void reload() {
    }
}
