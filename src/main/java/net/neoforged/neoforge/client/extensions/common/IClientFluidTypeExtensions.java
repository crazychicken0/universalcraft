package net.neoforged.neoforge.client.extensions.common;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandler;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;

/**
 * NeoForge's client side of a fluid type: its textures and tint. Written from NeoForge 21.10's signatures; the methods
 * that take a NeoForge FluidType or FluidStack are left out, as this layer has neither, so mods calling them stay
 * blocked.
 *
 * <p>On Fabric a fluid's textures and tint come from its {@link FluidRenderHandler}, which the game's own fluids and
 * every Fabric mod's fluids register. {@link #of(Fluid)} answers from that handler: its sprites are the still, flowing
 * and overlay textures NeoForge's extension names, and its colour, opaque, is the tint. A fluid without a handler gets
 * {@link #DEFAULT}, as a NeoForge fluid type without client extensions does.
 */
public interface IClientFluidTypeExtensions {
    IClientFluidTypeExtensions DEFAULT = new IClientFluidTypeExtensions() { };

    static IClientFluidTypeExtensions of(FluidState state) {
        return of(state.getType());
    }

    static IClientFluidTypeExtensions of(Fluid fluid) {
        FluidRenderHandler handler = FluidRenderHandlerRegistry.INSTANCE.get(fluid);
        return handler == null ? DEFAULT : new FromFabric(handler, fluid);
    }

    default int getTintColor() {
        return 0xFFFFFFFF;
    }

    default ResourceLocation getStillTexture() {
        return null;
    }

    default ResourceLocation getFlowingTexture() {
        return null;
    }

    default ResourceLocation getOverlayTexture() {
        return null;
    }

    default ResourceLocation getStillTexture(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
        return getStillTexture();
    }

    default ResourceLocation getFlowingTexture(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
        return getFlowingTexture();
    }

    default ResourceLocation getOverlayTexture(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
        return getOverlayTexture();
    }

    default int getTintColor(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
        return getTintColor();
    }

    /** Whether this drew the fluid itself; false lets the game's fluid renderer draw it, as in NeoForge. */
    default boolean renderFluid(FluidState fluidState, BlockAndTintGetter getter, BlockPos pos, VertexConsumer vertexConsumer, BlockState blockState) {
        return false;
    }

    /** The extension of a fluid that has a Fabric render handler. */
    final class FromFabric implements IClientFluidTypeExtensions {
        private final FluidRenderHandler handler;
        private final Fluid fluid;

        FromFabric(FluidRenderHandler handler, Fluid fluid) {
            this.handler = handler;
            this.fluid = fluid;
        }

        private static ResourceLocation name(TextureAtlasSprite[] sprites, int i) {
            return sprites != null && sprites.length > i && sprites[i] != null ? sprites[i].contents().name() : null;
        }

        private TextureAtlasSprite[] sprites(BlockAndTintGetter getter, BlockPos pos, FluidState state) {
            return handler.getFluidSprites(getter, pos, state);
        }

        /** Handlers are asked without a world for the textures that do not depend on one, as Fabric's own item code does. */
        private TextureAtlasSprite[] plain() {
            return sprites(null, null, fluid.defaultFluidState());
        }

        @Override
        public ResourceLocation getStillTexture() {
            return name(plain(), 0);
        }

        @Override
        public ResourceLocation getFlowingTexture() {
            return name(plain(), 1);
        }

        @Override
        public ResourceLocation getOverlayTexture() {
            return name(plain(), 2);
        }

        @Override
        public int getTintColor() {
            return 0xFF000000 | handler.getFluidColor(null, null, fluid.defaultFluidState());
        }

        @Override
        public ResourceLocation getStillTexture(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
            return name(sprites(getter, pos, state), 0);
        }

        @Override
        public ResourceLocation getFlowingTexture(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
            return name(sprites(getter, pos, state), 1);
        }

        @Override
        public ResourceLocation getOverlayTexture(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
            return name(sprites(getter, pos, state), 2);
        }

        @Override
        public int getTintColor(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
            return 0xFF000000 | handler.getFluidColor(getter, pos, state);
        }
    }
}
