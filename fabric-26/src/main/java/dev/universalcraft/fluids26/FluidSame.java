package dev.universalcraft.fluids26;

import net.minecraft.world.level.material.Fluid;

/**
 * Forge's (and 1.20.1's) Fluid.isSame, which 26.4 dropped with its two-object fluids. FluidSameMixin gives it to every
 * fluid as {@code ==}; ForgeFlowingFluid and mods' fluids override it.
 */
public interface FluidSame {
    boolean isSame(Fluid other);
}
