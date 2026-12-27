package dev.universalcraft.render;

import dev.universalcraft.forge.ForgeFluids;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandler;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidType;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Forge fluid types' client extensions, and the Fabric render handlers made from them so that the game draws Forge
 * mods' fluids in the world with their own textures and tint.
 */
public final class RenderFluids {
    private static final Map<FluidType, IClientFluidTypeExtensions> EXTENSIONS = new ConcurrentHashMap<>();

    private RenderFluids() {}

    /** Forge's client side of the game's own two fluids, which mods' screens and tank models draw from. */
    private static final IClientFluidTypeExtensions WATER = new Vanilla("block/water_still", "block/water_flow", "block/water_overlay", 0xFF3F76E4);
    private static final IClientFluidTypeExtensions LAVA = new Vanilla("block/lava_still", "block/lava_flow", null, 0xFFFFFFFF);

    private record Vanilla(String still, String flowing, String overlay, int tint) implements IClientFluidTypeExtensions {
        @Override
        public ResourceLocation getStillTexture() {
            return ResourceLocation.withDefaultNamespace(still);
        }

        @Override
        public ResourceLocation getFlowingTexture() {
            return ResourceLocation.withDefaultNamespace(flowing);
        }

        @Override
        public ResourceLocation getOverlayTexture() {
            return overlay == null ? null : ResourceLocation.withDefaultNamespace(overlay);
        }

        @Override
        public int getTintColor() {
            return tint;
        }
    }

    /** What the type gave initializeClient, asked once; DEFAULT if it gave nothing. */
    public static IClientFluidTypeExtensions extensions(FluidType type) {
        if (type == null) return IClientFluidTypeExtensions.DEFAULT;
        if (type == ForgeFluids.WATER_TYPE) return WATER;
        if (type == ForgeFluids.LAVA_TYPE) return LAVA;
        return EXTENSIONS.computeIfAbsent(type, t -> {
            IClientFluidTypeExtensions[] given = {IClientFluidTypeExtensions.DEFAULT};
            t.initializeClient(e -> given[0] = e);
            return given[0];
        });
    }

    /**
     * Gives every fluid of a Forge mod that has textures, and no Fabric handler yet, a handler that answers with them.
     * Run on the client after client setup, when every mod has registered its fluids.
     */
    public static void registerHandlers() {
        for (Fluid fluid : BuiltInRegistries.FLUID) {
            FluidType type = ForgeFluids.type(fluid);
            if (type == ForgeFluids.EMPTY_TYPE || type == ForgeFluids.WATER_TYPE || type == ForgeFluids.LAVA_TYPE) continue;
            if (FluidRenderHandlerRegistry.INSTANCE.get(fluid) != null) continue;
            IClientFluidTypeExtensions ext = extensions(type);
            if (ext == IClientFluidTypeExtensions.DEFAULT || ext.getStillTexture() == null) continue;
            FluidRenderHandlerRegistry.INSTANCE.register(fluid, new FromForge(ext));
        }
    }

    private static TextureAtlasSprite sprite(ResourceLocation texture) {
        return texture == null ? null
                : Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(TextureAtlas.LOCATION_BLOCKS).getSprite(texture);
    }

    /**
     * Sprites and tint as the extension names them, looked up in the block atlas each time (a map lookup), so they
     * follow resource reloads. Without a world, as for items, the extension is asked without one, as Forge did. Fabric's
     * fluid renderer takes the tint's colour only; an alpha in it, which Forge applied, is not.
     */
    record FromForge(IClientFluidTypeExtensions ext) implements FluidRenderHandler {
        @Override
        public TextureAtlasSprite[] getFluidSprites(BlockAndTintGetter view, BlockPos pos, FluidState state) {
            boolean placed = view != null && pos != null;
            ResourceLocation still = placed ? ext.getStillTexture(state, view, pos) : ext.getStillTexture();
            ResourceLocation flowing = placed ? ext.getFlowingTexture(state, view, pos) : ext.getFlowingTexture();
            ResourceLocation overlay = placed ? ext.getOverlayTexture(state, view, pos) : ext.getOverlayTexture();
            TextureAtlasSprite s = sprite(still);
            TextureAtlasSprite f = flowing == null ? s : sprite(flowing);
            return overlay == null ? new TextureAtlasSprite[] {s, f} : new TextureAtlasSprite[] {s, f, sprite(overlay)};
        }

        @Override
        public int getFluidColor(BlockAndTintGetter view, BlockPos pos, FluidState state) {
            return view != null && pos != null ? ext.getTintColor(state, view, pos) : ext.getTintColor();
        }
    }
}
