package dev.universalcraft.backend.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.universalcraft.api.UBlockBreakEvent;
import dev.universalcraft.api.UEvents;
import dev.universalcraft.api.ULevel;
import dev.universalcraft.api.UPlayer;
import dev.universalcraft.api.UPos;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The universal block break event, in place of the held item's "can it break this" check, with the experience it says
 * to drop dropped after a survival break.
 */
@Mixin(ServerPlayerGameMode.class)
abstract class U1GameModeMixin {
    @Shadow @Final protected ServerPlayer player;
    @Shadow protected ServerLevel level;

    @Shadow public abstract boolean isCreative();

    @Unique private int universalcraft$exp;
    @Unique private boolean universalcraft$removed;

    @WrapOperation(method = "destroyBlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;canDestroyBlock(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;)Z"))
    private boolean universalcraft$breakEvent(ItemStack held, BlockState state, Level level, BlockPos pos, Player player, Operation<Boolean> original) {
        universalcraft$exp = 0;
        universalcraft$removed = false;
        boolean refused = !held.isEmpty() && !original.call(held, state, level, pos, player);
        UBlockBreakEvent event = UEvents.host().breakBlock((ULevel) (Object) level, (UPos) (Object) pos, (UPlayer) (Object) this.player, refused);
        universalcraft$exp = event.experience();
        return !event.cancelled();
    }

    @WrapOperation(method = "destroyBlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;removeBlock(Lnet/minecraft/core/BlockPos;Z)Z"))
    private boolean universalcraft$removed(ServerLevel level, BlockPos pos, boolean moving, Operation<Boolean> original) {
        universalcraft$removed = original.call(level, pos, moving);
        return universalcraft$removed;
    }

    @Inject(method = "destroyBlock", at = @At("RETURN"))
    private void universalcraft$dropExperience(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        int exp = universalcraft$exp;
        universalcraft$exp = 0;
        if (cir.getReturnValueZ() && universalcraft$removed && exp > 0 && !isCreative()) {
            ((U1BlockInvoker) level.getBlockState(pos).getBlock()).universalcraft$popExperience(level, pos, exp);
        }
    }
}