package dev.universalcraft.shim;

import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;

/**
 * What a mod's own Fluid subclass from before 26.4 extends on 26.4 (fluids26-26.rules). 26.4's Fluid takes properties
 * (bucket key, sounds, drag, fog and others) where older fluids answered through methods; this gives the defaults,
 * which describe a fluid with no bucket, no sound, no drag and no fog, and the mod's own overrides (getBucket,
 * getPickupSound, getExplosionResistance and the rest) still answer. 26.4 also asks every fluid isFalling, which only
 * flowing fluids could be before; a plain fluid is not.
 */
public abstract class Fluids26Fluid extends Fluid {
    protected Fluids26Fluid() {
        super(Fluid.Properties.of());
    }

    protected Fluids26Fluid(Fluid.Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFalling(FluidState state) {
        return false;
    }
}
