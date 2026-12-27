package dev.universalcraft.fluids26.mixin;

import dev.universalcraft.fluids26.FluidSame;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Fluid.isSame on 26.4. For the game's own fluids, each one object since 26.4, it is {@code ==}, which is what 1.20.1's
 * isSame meant for them (WATER and FLOWING_WATER are both Fluids.WATER now). Converted mods call it and override it.
 */
@Mixin(Fluid.class)
abstract class FluidSameMixin implements FluidSame {
    @Override
    public boolean isSame(Fluid other) {
        return (Object) this == other;
    }
}
