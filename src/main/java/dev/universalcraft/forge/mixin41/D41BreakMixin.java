package dev.universalcraft.forge.mixin41;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.universalcraft.forge.ForgeItemHooks;
import dev.universalcraft.shim.Mb26States;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Forge's Block.onDestroyedByPlayer, which does the breaking itself (playerWillDestroy and the removal) for a block that
 * overrides it: a hanging tomato leaves its rope. Other blocks break as the game breaks them. The break event before it
 * is the universal layer's.
 */
@Mixin(ServerPlayerGameMode.class)
abstract class D41BreakMixin {
    @Shadow @Final protected ServerPlayer player;
    @Shadow protected ServerLevel level;

    @Unique
    private static boolean universalcraft$own(BlockState state) {
        return ForgeItemHooks.overrides(state.getBlock(), "onDestroyedByPlayer", BlockState.class, Level.class, BlockPos.class,
                Player.class, boolean.class, FluidState.class);
    }

    @WrapOperation(method = "destroyBlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;playerWillDestroy(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState universalcraft$willDestroy(Block block, Level world, BlockPos pos, BlockState state, Player who, Operation<BlockState> original) {
        return universalcraft$own(state) ? state : original.call(block, world, pos, state, who);
    }

    @WrapOperation(method = "destroyBlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;removeBlock(Lnet/minecraft/core/BlockPos;Z)Z"))
    private boolean universalcraft$destroyed(ServerLevel world, BlockPos pos, boolean moving, Operation<Boolean> original) {
        BlockState state = world.getBlockState(pos);
        if (!universalcraft$own(state)) return original.call(world, pos, moving);
        boolean harvest = !player.isCreative() && player.hasCorrectToolForDrops(state);
        return Mb26States.onDestroyedByPlayer(state, world, pos, player, harvest, world.getFluidState(pos));
    }
}