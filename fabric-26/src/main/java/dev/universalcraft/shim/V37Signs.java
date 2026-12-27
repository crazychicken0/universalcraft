package dev.universalcraft.shim;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.HangingSignRenderer;
import net.minecraft.client.renderer.blockentity.StandingSignRenderer;
import net.minecraft.client.renderer.blockentity.state.HangingSignRenderState;
import net.minecraft.client.renderer.blockentity.state.StandingSignRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Stand-ins for a mod's sign renderer that can not be made. 26.4 draws a sign's board as a block model and only its
 * text in the renderer, and a 1.20 mod's sign has no such model: the board of the game's sign of the same wood is
 * drawn for it, so the sign can be seen. The mod's own look of the board (its textures) is lost.
 */
final class V37Signs {
    private V37Signs() {
    }

    private static BlockModelRenderState board(BlockModelResolver resolver, BlockState state, String suffix) {
        String wood = SignBlock.getWoodType(state.getBlock()).name();
        Identifier id = Identifier.tryParse(wood);
        String path = (id == null ? "oak" : id.getPath()) + suffix;
        Block vanilla = BuiltInRegistries.BLOCK.getOptional(Identifier.withDefaultNamespace(path))
                .orElseGet(() -> BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace("oak" + suffix)));
        BlockModelRenderState board = new BlockModelRenderState();
        resolver.update(board, vanilla.withPropertiesOf(state), BlockDisplayContext.create());
        return board;
    }

    static final class Standing extends StandingSignRenderer {
        private final BlockModelResolver resolver;

        Standing(BlockEntityRendererProvider.Context context) {
            super(context);
            resolver = context.blockModelResolver();
        }

        private static final class State extends StandingSignRenderState {
            BlockModelRenderState board;
        }

        @Override
        public StandingSignRenderState createRenderState() {
            return new State();
        }

        @Override
        public void extractRenderState(SignBlockEntity sign, StandingSignRenderState state, float partial, Vec3 camera,
                                       ModelFeatureRenderer.CrumblingOverlay crumbling) {
            super.extractRenderState(sign, state, partial, camera, crumbling);
            BlockState block = sign.getBlockState();
            ((State) state).board = board(resolver, block, block.getBlock() instanceof WallSignBlock ? "_wall_sign" : "_sign");
        }

        @Override
        public void submit(StandingSignRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            ((State) state).board.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            super.submit(state, pose, collector, camera);
        }
    }

    static final class Hanging extends HangingSignRenderer {
        private final BlockModelResolver resolver;

        Hanging(BlockEntityRendererProvider.Context context) {
            super(context);
            resolver = context.blockModelResolver();
        }

        private static final class State extends HangingSignRenderState {
            BlockModelRenderState board;
        }

        @Override
        public HangingSignRenderState createRenderState() {
            return new State();
        }

        @Override
        public void extractRenderState(SignBlockEntity sign, HangingSignRenderState state, float partial, Vec3 camera,
                                       ModelFeatureRenderer.CrumblingOverlay crumbling) {
            super.extractRenderState(sign, state, partial, camera, crumbling);
            BlockState block = sign.getBlockState();
            ((State) state).board = board(resolver, block,
                    block.getBlock() instanceof WallHangingSignBlock ? "_wall_hanging_sign" : "_hanging_sign");
        }

        @Override
        public void submit(HangingSignRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            ((State) state).board.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            super.submit(state, pose, collector, camera);
        }
    }
}
