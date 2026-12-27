package dev.universalcraft.forge.hooks26;

import dev.universalcraft.forge.H26Hooks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

/** Forge's piston hooks of Block with Forge's defaults (hooks26); converted mods' blocks override them. */
@Mixin(Block.class)
abstract class H26BlockMixin implements H26Hooks.BlockHooks {
    /** Forge's default: null, which leaves the state's own push reaction. */
    @Override
    public @Nullable PushReaction getPistonPushReaction(BlockState state) {
        return null;
    }

    @Override
    public boolean isSlimeBlock(BlockState state) {
        return state.getBlock() == Blocks.SLIME_BLOCK;
    }

    @Override
    public boolean isStickyBlock(BlockState state) {
        return H26Hooks.defaultSticky(state);
    }

    @Override
    public boolean canStickTo(BlockState state, BlockState other) {
        return H26Hooks.defaultCanStickTo(state, other);
    }

    /** Forge's default: the game's own burn odds; none for a waterlogged block. */
    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction face) {
        return state.getValueOrElse(BlockStateProperties.WATERLOGGED, false) ? 0
                : ((H26FireAccessor) Blocks.FIRE).universalcraft$burnOdds().getInt(state.getBlock());
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction face) {
        return state.getValueOrElse(BlockStateProperties.WATERLOGGED, false) ? 0
                : ((H26FireAccessor) Blocks.FIRE).universalcraft$igniteOdds().getInt(state.getBlock());
    }
}
