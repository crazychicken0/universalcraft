package net.neoforged.neoforge.client.extensions.common;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

/**
 * The copy for 26.4: NeoForge's client side of a fluid type (see the 1.21.10 copy). 26.4 has no fluid render handlers;
 * every fluid, the game's own and every mod's, has a baked fluid model, whose still, flowing and overlay textures and
 * tint answer here.
 */
public interface IClientFluidTypeExtensions {
    IClientFluidTypeExtensions DEFAULT = new IClientFluidTypeExtensions() { };

    static IClientFluidTypeExtensions of(FluidState state) {
        return of(state.getType());
    }

    static IClientFluidTypeExtensions of(Fluid fluid) {
        return fluid == Fluids.EMPTY ? DEFAULT : new FromModel(fluid);
    }

    default int getTintColor() {
        return 0xFFFFFFFF;
    }

    default Identifier getStillTexture() {
        return null;
    }

    default Identifier getFlowingTexture() {
        return null;
    }

    default Identifier getOverlayTexture() {
        return null;
    }

    // FluidStack comes from the user's NeoForge jar. The conversion rules preserve stack-specific overrides
    // without requiring that optional jar to load this interface. NeoForge defaults use the fluid's base values.
    default Identifier getStillTexture(Object stack) {
        return getStillTexture();
    }

    default Identifier getFlowingTexture(Object stack) {
        return getFlowingTexture();
    }

    default Identifier getOverlayTexture(Object stack) {
        return getOverlayTexture();
    }

    default int getTintColor(Object stack) {
        return getTintColor();
    }

    default Identifier getStillTexture(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
        return getStillTexture();
    }

    default Identifier getFlowingTexture(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
        return getFlowingTexture();
    }

    default Identifier getOverlayTexture(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
        return getOverlayTexture();
    }

    default int getTintColor(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
        return getTintColor();
    }

    /** 1.21.1's common block view maps to BlockAndLightGetter. A real client level also supplies biome tint. */
    default int getTintColor(FluidState state, BlockAndLightGetter getter, BlockPos pos) {
        return getTintColor(state, getter instanceof BlockAndTintGetter tinted ? tinted : null, pos);
    }

    /** Whether this drew the fluid itself; false lets the game's fluid renderer draw it, as in NeoForge. */
    default boolean renderFluid(FluidState fluidState, BlockAndTintGetter getter, BlockPos pos, VertexConsumer vertexConsumer, BlockState blockState) {
        return false;
    }

    /** The extension of a fluid the game has a model for. The models are asked each time: a reload bakes new ones. */
    final class FromModel implements IClientFluidTypeExtensions {
        private final Fluid fluid;

        FromModel(Fluid fluid) {
            this.fluid = fluid;
        }

        private FluidModel model(FluidState state) {
            return Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(state);
        }

        private FluidModel model() {
            return model(fluid.defaultFluidState());
        }

        @Override
        public Identifier getStillTexture() {
            return model().stillMaterial().sprite().contents().name();
        }

        @Override
        public Identifier getFlowingTexture() {
            return model().flowingMaterial().sprite().contents().name();
        }

        @Override
        public Identifier getOverlayTexture() {
            FluidModel model = model();
            return model.overlayMaterial() == null ? null : model.overlayMaterial().sprite().contents().name();
        }

        @Override
        public int getTintColor() {
            BlockTintSource tint = model().tintSource();
            return tint == null ? 0xFFFFFFFF : 0xFF000000 | tint.color(fluid.defaultFluidState().createLegacyBlock());
        }

        @Override
        public int getTintColor(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
            BlockTintSource tint = model(state).tintSource();
            if (tint == null) return 0xFFFFFFFF;
            return 0xFF000000 | (getter == null || pos == null ? tint.color(state.createLegacyBlock())
                    : tint.colorInWorld(state.createLegacyBlock(), getter, pos));
        }
    }
}
