package dev.universalcraft.forge.mixin4;

import dev.universalcraft.forge.ForgeItemHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

/** Forge's BlockState hooks, which ask the block. */
@Mixin(BlockState.class)
abstract class ForgeBlockHookStateMixin implements ForgeItemHooks.StateAccess {
    @Override
    public ItemStack getCloneItemStack(HitResult target, BlockGetter level, BlockPos pos, Player player) {
        BlockState self = (BlockState) (Object) this;
        return ((ForgeItemHooks.BlockAccess) self.getBlock()).getCloneItemStack(self, target, level, pos, player);
    }

    @Override
    public @Nullable PathType getBlockPathType(BlockGetter level, BlockPos pos, @Nullable Mob mob) {
        BlockState self = (BlockState) (Object) this;
        return ((ForgeItemHooks.BlockAccess) self.getBlock()).getBlockPathType(self, level, pos, mob);
    }
}