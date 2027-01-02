package dev.universalcraft.render;

import dev.universalcraft.forge.ForgeFluids;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidType;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Forge fluid types' client extensions, and on 26.4 the fluid models made from them, so that the game draws Forge mods'
 * fluids in the world with their own textures and tint. 26.4 bakes a fluid's look from a {@link FluidModel.Unbaked} at
 * every model reload; Fabric API adds the ones registered with {@link FluidRenderingRegistry} to that bake, reading its
 * registry each time. Registering before a reload's bake is enough: at client start, and again from the model loading
 * plugin at each reload for fluids that came later (its initialize runs before the reload bakes).
 */
public final class RenderFluids {
    private static final Map<FluidType, IClientFluidTypeExtensions> EXTENSIONS = new ConcurrentHashMap<>();
    private static final Set<Fluid> REGISTERED = ConcurrentHashMap.newKeySet();

    private RenderFluids() {}

    /** Forge's client side of the game's own two fluids, which mods' screens and tank models draw from. */
    private static final IClientFluidTypeExtensions WATER = new Vanilla("block/water_still", "block/water_flow", "block/water_overlay", 0xFF3F76E4);
    private static final IClientFluidTypeExtensions LAVA = new Vanilla("block/lava_still", "block/lava_flow", null, 0xFFFFFFFF);

    private record Vanilla(String still, String flowing, String overlay, int tint) implements IClientFluidTypeExtensions {
        @Override
        public Identifier getStillTexture() {
            return Identifier.withDefaultNamespace(still);
        }

        @Override
        public Identifier getFlowingTexture() {
            return Identifier.withDefaultNamespace(flowing);
        }

        @Override
        public Identifier getOverlayTexture() {
            return overlay == null ? null : Identifier.withDefaultNamespace(overlay);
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
     * Gives every fluid of a Forge mod that has textures, and no Fabric model yet, a fluid model of them. Each fluid
     * once: a fluid another mod gave a model to keeps it.
     */
    public static synchronized void registerHandlers() {
        for (Fluid fluid : BuiltInRegistries.FLUID) {
            if (REGISTERED.contains(fluid)) continue;
            FluidType type = ForgeFluids.type(fluid);
            if (type == ForgeFluids.EMPTY_TYPE || type == ForgeFluids.WATER_TYPE || type == ForgeFluids.LAVA_TYPE) continue;
            if (FluidRenderingRegistry.getOverride(fluid) != null) continue;
            IClientFluidTypeExtensions ext = extensions(type);
            if (ext == IClientFluidTypeExtensions.DEFAULT || ext.getStillTexture() == null) continue;
            Identifier still = ext.getStillTexture(), flowing = ext.getFlowingTexture(), overlay = ext.getOverlayTexture();
            FluidRenderingRegistry.register(fluid, new FluidModel.Unbaked(new Material(still), new Material(flowing == null ? still : flowing),
                    overlay == null ? null : new Material(overlay), new Tint(ext)));
            REGISTERED.add(fluid);
        }
    }

    /**
     * The model of a registered fluid from the textures its mod names now, made at its first use after a reload into
     * the given cache; null if the fluid is not one of these. A mod may only learn its textures during the reload
     * (Mantle reads them from resource files), after the bake has already asked.
     */
    public static FluidModel late(Fluid fluid, Map<Fluid, FluidModel> cache) {
        if (!REGISTERED.contains(fluid)) return null;
        return cache.computeIfAbsent(fluid, f -> {
            IClientFluidTypeExtensions ext = extensions(ForgeFluids.type(f));
            Identifier still = ext.getStillTexture(), flowing = ext.getFlowingTexture(), overlay = ext.getOverlayTexture();
            if (still == null) return null;
            var atlas = net.minecraft.client.Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(net.minecraft.data.AtlasIds.BLOCKS);
            var sprite = atlas.getSprite(still);
            if (sprite == atlas.missingSprite()) return null;
            return new FluidModel(net.minecraft.client.renderer.chunk.ChunkSectionLayer.TRANSLUCENT, new Material.Baked(sprite, false),
                    new Material.Baked(atlas.getSprite(flowing == null ? still : flowing), false),
                    overlay == null ? null : new Material.Baked(atlas.getSprite(overlay), false), new Tint(ext));
        });
    }

    /**
     * The extension's tint. 26.4 takes the textures once per reload, so a fluid whose textures change with its place
     * (Forge's getStillTexture with a level and position) shows its plain ones.
     */
    record Tint(IClientFluidTypeExtensions ext) implements BlockTintSource {
        @Override
        public int color(BlockState state) {
            return ext.getTintColor();
        }

        @Override
        public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
            return ext.getTintColor(state.getFluidState(), level, pos);
        }
    }
}
