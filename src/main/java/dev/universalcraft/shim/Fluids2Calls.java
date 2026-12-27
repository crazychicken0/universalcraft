package dev.universalcraft.shim;

import dev.universalcraft.forge.fluids2.ForgeEntityFluids;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.fluids.FluidType;

/** Forge 1.20.1's entity fluid calls that the game lacks on both targets (fluids2.rules). */
public final class Fluids2Calls {
    private Fluids2Calls() { }

    /**
     * Forge's Entity.getFluidTypeHeight: how deep the entity's box was in fluids of that type at its last fluid update
     * (0 when not in it). Measured for every type, the game's water and lava included (ForgeEntityFluids.update).
     */
    public static double getFluidTypeHeight(Entity entity, FluidType type) {
        return ForgeEntityFluids.height(entity, type);
    }
}
