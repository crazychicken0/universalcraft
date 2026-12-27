package dev.universalcraft.forge.fluids3;

import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * The origin of the game's per-spread search context (FlowingFluid.SpreadContext, since 1.21.2, a protected nested
 * class, hence named by string), for 1.20.1's getSlopeDistance, which took it as sourcePos
 * (dev.universalcraft.shim.Fluids3Forge).
 */
@Mixin(targets = "net.minecraft.world.level.material.FlowingFluid$SpreadContext")
public interface Fluids3SpreadAccess {
    @Accessor("origin")
    BlockPos universalcraft$origin();
}
