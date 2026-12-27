package net.neoforged.neoforge.client.textures;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.material.FluidState;

/** The copy for 26.4: a fluid's sprites are those of its baked fluid model (still, flowing and, if any, overlay). */
public final class FluidSpriteCache {
    private FluidSpriteCache() {}

    public static TextureAtlasSprite[] getFluidSprites(BlockAndTintGetter getter, BlockPos pos, FluidState state) {
        FluidModel model = Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(state);
        return new TextureAtlasSprite[] {model.stillMaterial().sprite(), model.flowingMaterial().sprite(),
                model.overlayMaterial() == null ? null : model.overlayMaterial().sprite()};
    }

    public static TextureAtlasSprite getSprite(Identifier texture) {
        return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(TextureAtlas.LOCATION_BLOCKS).getSprite(texture);
    }

    /** NeoForge cleared its cache here; this one keeps none, the models answer each time. */
    public static void reload() {
    }
}
