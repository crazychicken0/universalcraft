package dev.universalcraft.forge.fluids3;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The game's own test whether a block can hold a fluid, for 1.20.1's canHoldFluid (dev.universalcraft.shim.Fluids3Forge). */
@Mixin(FlowingFluid.class)
public interface Fluids3FlowingAccess {
    @Invoker("canHoldFluid")
    static boolean universalcraft$canHoldFluid(BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
        throw new AssertionError();
    }
}
