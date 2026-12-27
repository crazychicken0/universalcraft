package dev.universalcraft.forge.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Forge's BreakSpeed, where the player's digging speed for a block is worked out. As in Forge, a cancelled event
 * makes the speed -1, so the block is not dug.
 */
@Mixin(BlockBehaviour.class)
abstract class ForgeBreakSpeedMixin {
    @WrapOperation(method = "getDestroyProgress", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getDestroySpeed(Lnet/minecraft/world/level/block/state/BlockState;)F"))
    private float universalcraft$breakSpeed(Player player, BlockState state, Operation<Float> original, BlockState self, Player same, BlockGetter level, BlockPos pos) {
        PlayerEvent.BreakSpeed event = new PlayerEvent.BreakSpeed(player, state, original.call(player, state), pos);
        return MinecraftForge.EVENT_BUS.post(event) ? -1.0F : event.getNewSpeed();
    }
}