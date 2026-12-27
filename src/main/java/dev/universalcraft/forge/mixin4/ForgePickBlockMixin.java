package dev.universalcraft.forge.mixin4;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.universalcraft.forge.ForgeItemHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Forge's Block.getCloneItemStack with the hit and the player, for blocks that override it. Picking moved to the
 * server, which is told only the block's position, so the hit is the player's own ray to it, as the client's was.
 */
@Mixin(ServerGamePacketListenerImpl.class)
abstract class ForgePickBlockMixin {
    @Shadow public ServerPlayer player;

    @WrapOperation(method = "handlePickItemFromBlock", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;getCloneItemStack(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;Z)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack universalcraft$pick(BlockState state, LevelReader level, BlockPos pos, boolean data, Operation<ItemStack> original) {
        if (!ForgeItemHooks.overrides(state.getBlock(), "getCloneItemStack", BlockState.class, HitResult.class, BlockGetter.class, BlockPos.class, Player.class)) {
            return original.call(state, level, pos, data);
        }
        HitResult hit = player.pick(player.blockInteractionRange(), 1.0F, false);
        if (!(hit instanceof BlockHitResult b && b.getType() == HitResult.Type.BLOCK && b.getBlockPos().equals(pos))) {
            hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        }
        return ((ForgeItemHooks.StateAccess) state).getCloneItemStack(hit, level, pos, player);
    }
}