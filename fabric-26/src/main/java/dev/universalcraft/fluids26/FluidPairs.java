package dev.universalcraft.fluids26;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;

/**
 * The one test the fluids26 pair mixins put in place of {@code FluidState.is(fluid)}: Forge's
 * {@code state.getType().isSame(fluid)}, which is where 1.20.1's game asked isSame. For the game's own fluids isSame is
 * {@code ==}, so the answer is the same as 26.4's.
 */
public final class FluidPairs {
    private FluidPairs() { }

    public static boolean same(FluidState state, Object other, Operation<Boolean> original) {
        if (other instanceof Fluid fluid) return ((FluidSame) state.getType()).isSame(fluid);
        return original.call(state, other);
    }
}
