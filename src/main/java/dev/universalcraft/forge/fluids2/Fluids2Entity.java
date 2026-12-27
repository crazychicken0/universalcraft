package dev.universalcraft.forge.fluids2;

import it.unimi.dsi.fastutil.objects.Object2DoubleMap;
import net.minecraftforge.fluids.FluidType;

/**
 * What Forge 1.20.1 kept on every entity about the fluids around it (its forgeFluidTypeHeight map and
 * forgeFluidTypeOnEyes), added to the game's Entity by {@link Fluids2EntityMixin} and filled by {@link ForgeEntityFluids}.
 */
public interface Fluids2Entity {
    /** Height of each fluid type the entity's box is in, as of its last fluid update; absent types are not entered. */
    Object2DoubleMap<FluidType> universalcraft$typeHeights();

    /** The fluid type at the entity's eyes, as of its last fluid update (the empty type for none). */
    FluidType universalcraft$eyeType();

    void universalcraft$setEyeType(FluidType type);
}
