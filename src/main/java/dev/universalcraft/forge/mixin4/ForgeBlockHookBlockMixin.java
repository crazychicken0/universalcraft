package dev.universalcraft.forge.mixin4;

import dev.universalcraft.forge.ForgeItemHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

/** Forge's block hooks with Forge's default answers; converted mods' blocks override them. */
@Mixin(Block.class)
abstract class ForgeBlockHookBlockMixin implements ForgeItemHooks.BlockAccess {
    /** Forge's default is the game's pick result (without block entity data, which the game adds itself). */
    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos, Player player) {
        if (level instanceof LevelReader reader) return state.getCloneItemStack(reader, pos, false);
        return new ItemStack((Block) (Object) this);
    }

    @Override
    public @Nullable PathType getBlockPathType(BlockState state, BlockGetter level, BlockPos pos, @Nullable Mob mob) {
        return ForgeItemHooks.defaultPathType(state);
    }
}