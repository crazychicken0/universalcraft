package dev.universalcraft.forge.mixin7;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forge's server-side events of ServerPlayerGameMode, at Forge's places: LeftClickBlock as a digging action comes in;
 * PlayerDestroyItemEvent when the digging tool breaks; RightClickBlock before an item is used on a
 * block, whose results decide whether the block and the item are used. (BlockEvent.BreakEvent is the universal layer's.)
 */
@Mixin(ServerPlayerGameMode.class)
abstract class T7GameModeMixin {
    @Shadow @Final protected ServerPlayer player;
    @Shadow protected ServerLevel level;
    @Shadow private GameType gameModeForPlayer;

    @Shadow public abstract boolean isCreative();

    @Unique private PlayerInteractEvent.LeftClickBlock universalcraft$leftClick;
    @Unique private PlayerInteractEvent.RightClickBlock universalcraft$rightClick;

    @Inject(method = "handleBlockBreakAction", at = @At("HEAD"), cancellable = true)
    private void universalcraft$leftClickBlock(BlockPos pos, ServerboundPlayerActionPacket.Action action, Direction face, int maxBuildHeight, int sequence, CallbackInfo ci) {
        PlayerInteractEvent.LeftClickBlock event = ForgeHooks.onLeftClickBlock(player, pos, face, action);
        universalcraft$leftClick = event;
        if (event.isCanceled() || (!isCreative() && event.getResult() == Event.Result.DENY)) ci.cancel();
    }

    @WrapOperation(method = "handleBlockBreakAction", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;attack(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;)V"))
    private void universalcraft$attackBlock(BlockState state, Level level, BlockPos pos, Player player, Operation<Void> original) {
        if (universalcraft$leftClick == null || universalcraft$leftClick.getUseBlock() != Event.Result.DENY) original.call(state, level, pos, player);
    }

    @WrapOperation(method = "destroyBlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;mineBlock(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;)V"))
    private void universalcraft$destroyItem(ItemStack stack, Level level, BlockState state, BlockPos pos, Player player, Operation<Void> original) {
        ItemStack before = stack.copy();
        original.call(stack, level, state, pos, player);
        if (stack.isEmpty() && !before.isEmpty()) ForgeEventFactory.onPlayerDestroyItem(player, before, InteractionHand.MAIN_HAND);
    }

    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void universalcraft$rightClickBlock(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        universalcraft$rightClick = null;
        BlockPos pos = hit.getBlockPos();
        if (!level.getBlockState(pos).getBlock().isEnabled(level.enabledFeatures())) return;
        PlayerInteractEvent.RightClickBlock event = ForgeHooks.onRightClickBlock(player, hand, pos, hit);
        if (event.isCanceled()) {
            cir.setReturnValue(event.getCancellationResult());
            return;
        }
        universalcraft$rightClick = event;
    }

    /** hooks26: Forge's ItemStack.onItemUseFirst, after RightClickBlock and unless it denied the item, before the block is used. */
    @Inject(method = "useItemOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;getMainHandItem()Lnet/minecraft/world/item/ItemStack;", ordinal = 0), cancellable = true)
    private void universalcraft$useItemFirst(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        if (universalcraft$rightClick != null && universalcraft$rightClick.getUseItem() == Event.Result.DENY) return;
        InteractionResult first = dev.universalcraft.forge.H26Hooks.useFirst(stack, new UseOnContext(player, hand, hit));
        if (first != InteractionResult.PASS) cir.setReturnValue(first);
    }

    @WrapOperation(method = "useItemOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;isSecondaryUseActive()Z"))
    private boolean universalcraft$useBlockAllowed(ServerPlayer player, Operation<Boolean> original) {
        if (universalcraft$rightClick != null && universalcraft$rightClick.getUseBlock() == Event.Result.ALLOW) return false;
        return original.call(player);
    }

    @WrapOperation(method = "useItemOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;useItemOn(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;"))
    private InteractionResult universalcraft$useBlockWithItem(BlockState state, ItemStack stack, Level level, Player player, InteractionHand hand, BlockHitResult hit, Operation<InteractionResult> original) {
        if (universalcraft$rightClick != null && universalcraft$rightClick.getUseBlock() == Event.Result.DENY) return InteractionResult.TRY_WITH_EMPTY_HAND;
        return original.call(state, stack, level, player, hand, hit);
    }

    @WrapOperation(method = "useItemOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;useWithoutItem(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;"))
    private InteractionResult universalcraft$useBlock(BlockState state, Level level, Player player, BlockHitResult hit, Operation<InteractionResult> original) {
        if (universalcraft$rightClick != null && universalcraft$rightClick.getUseBlock() == Event.Result.DENY) return InteractionResult.PASS;
        return original.call(state, level, player, hit);
    }

    @WrapOperation(method = "useItemOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;useOn(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;"))
    private InteractionResult universalcraft$useItem(ItemStack stack, UseOnContext context, Operation<InteractionResult> original) {
        if (universalcraft$rightClick != null && universalcraft$rightClick.getUseItem() == Event.Result.DENY) return InteractionResult.PASS;
        return original.call(stack, context);
    }
}