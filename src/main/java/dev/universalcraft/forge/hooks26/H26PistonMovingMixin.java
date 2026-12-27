package dev.universalcraft.forge.hooks26;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.universalcraft.forge.H26Hooks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Forge's moving piston block asked isSlimeBlock where the game asks for the slime block (fabric-26 has its own copy). */
@Mixin(PistonMovingBlockEntity.class)
abstract class H26PistonMovingMixin {
    @WrapOperation(method = "moveCollidedEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"))
    private static boolean universalcraft$forgeSlime(BlockState state, Block block, Operation<Boolean> original) {
        return H26Hooks.isSlime(state, block, original.call(state, block));
    }
}
