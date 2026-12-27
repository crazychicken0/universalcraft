package dev.universalcraft.render.ext;

import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * NeoForge 21.10's additions to BlockStateModel, which a mixin adds to every model: the parts and particle of a model
 * placed in the world. NeoForge's defaults, which these are, ignore the place; models that use it override them.
 */
public interface NeoBlockStateModel {
    default void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockModelPart> parts) {
        ((BlockStateModel) this).collectParts(random, parts);
    }

    default List<BlockModelPart> collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
        List<BlockModelPart> parts = new ArrayList<>();
        collectParts(level, pos, state, random, parts);
        return parts;
    }

    default TextureAtlasSprite particleIcon(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        return ((BlockStateModel) this).particleIcon();
    }

    /** What NeoForge caches models' geometry under; null, its default, means the model has no such key. */
    default Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
        return null;
    }
}