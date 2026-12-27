package dev.universalcraft.forge.mixin;

import dev.universalcraft.forge.ForgeFluids;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidType;
import org.spongepowered.asm.mixin.Mixin;

/** Forge's Fluid.getFluidType: the game's fluids get Forge's types for them; converted mods' fluids override it. */
@Mixin(Fluid.class)
abstract class FluidTypeMixin implements ForgeFluids.Access {
    @Override
    public FluidType getFluidType() {
        return ForgeFluids.defaultType((Fluid) (Object) this);
    }
}
