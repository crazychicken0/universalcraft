package net.minecraftforge.client.extensions.common;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.universalcraft.forge.ForgeFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;

/**
 * Forge 1.20.1's client side of a fluid type: its textures and tint, which a mod's FluidType hands over in
 * initializeClient. Written from Forge's signatures. Left out: the screen overlay and fog methods, whose parameters
 * (FogRenderer.FogMode, FogShape) no longer exist, so mods that override them stay blocked on those classes.
 *
 * <p>Forge asked the type in its constructor, on the client; here it is asked the first time {@link #of(FluidType)}
 * is, which answers the same to every caller. The textures also reach the game's own fluid rendering:
 * {@code RenderFluids} gives each such fluid a Fabric render handler built from them.
 */
public interface IClientFluidTypeExtensions {
    IClientFluidTypeExtensions DEFAULT = new IClientFluidTypeExtensions() { };

    static IClientFluidTypeExtensions of(FluidState state) {
        return of(state.getType());
    }

    static IClientFluidTypeExtensions of(Fluid fluid) {
        return of(ForgeFluids.type(fluid));
    }

    static IClientFluidTypeExtensions of(FluidType type) {
        return dev.universalcraft.render.RenderFluids.extensions(type);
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

    default ResourceLocation getRenderOverlayTexture(net.minecraft.client.Minecraft mc) {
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

    default int getTintColor(FluidStack stack) {
        return getTintColor();
    }

    default ResourceLocation getStillTexture(FluidStack stack) {
        return getStillTexture();
    }

    default ResourceLocation getFlowingTexture(FluidStack stack) {
        return getFlowingTexture();
    }

    default ResourceLocation getOverlayTexture(FluidStack stack) {
        return getOverlayTexture();
    }

    /** Whether this drew the fluid itself; false lets the game's fluid renderer draw it, as in Forge. */
    default boolean renderFluid(FluidState fluidState, BlockAndTintGetter getter, BlockPos pos, VertexConsumer vertexConsumer, BlockState blockState) {
        return false;
    }
}
