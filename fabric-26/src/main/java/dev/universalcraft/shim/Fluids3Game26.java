package dev.universalcraft.shim;

import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluids;

/** The game's fluid constants that 26.4 merged (fluids3-26.rules). */
public final class Fluids3Game26 {
    private Fluids3Game26() { }

    /**
     * Fluids.FLOWING_WATER: on 26.4 flowing water is a state of Fluids.WATER (SOURCE false), so the fluid of every
     * flowing water block is WATER. Code that registers or looks something up for both WATER and FLOWING_WATER (fluid
     * render handlers, colour providers) does so twice for WATER; code that compares a fluid with FLOWING_WATER to tell
     * flowing water from a source now matches sources too.
     */
    public static FlowingFluid flowingWater() {
        return Fluids.WATER;
    }

    /** Fluids.FLOWING_LAVA, the same for lava. */
    public static FlowingFluid flowingLava() {
        return Fluids.LAVA;
    }
}
