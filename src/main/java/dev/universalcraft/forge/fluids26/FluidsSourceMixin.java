package dev.universalcraft.forge.fluids26;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.universalcraft.shim.FluidsCalls;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Forge's rule for new sources: its patched getNewLiquid counts only the neighbouring sources whose fluid type allows
 * conversion there (FluidState.canConvertToSource(level, pos)), and asks nothing else. The game counts all neighbouring
 * sources and then asks the fluid once; for a Forge fluid that one question becomes Forge's count of the same sources.
 * The game's own fluids are left alone.
 */
@Mixin(FlowingFluid.class)
abstract class FluidsSourceMixin {
    @WrapOperation(method = "getNewLiquid", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/material/FlowingFluid;canConvertToSource(Lnet/minecraft/server/level/ServerLevel;)Z"))
    private boolean universalcraft$forgeSources(FlowingFluid self, ServerLevel level, Operation<Boolean> original,
                                                @Local(argsOnly = true) BlockPos pos, @Local(argsOnly = true) BlockState state) {
        if (!(self instanceof ForgeFlowingFluid)) return original.call(self, level);
        return FluidsCalls.convertibleSources(self, level, pos, state) >= 2;
    }
}
