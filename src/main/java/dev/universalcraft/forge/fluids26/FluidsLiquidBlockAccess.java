package dev.universalcraft.forge.fluids26;

import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

/** What Forge's supplier-made LiquidBlock (FluidsLiquidBlock) needs to take its fluid late. */
@Mixin(LiquidBlock.class)
public interface FluidsLiquidBlockAccess {
    @Accessor("fluid")
    FlowingFluid universalcraft$fluid();

    @Mutable
    @Accessor("fluid")
    void universalcraft$setFluid(FlowingFluid fluid);

    @Accessor("stateCache")
    List<FluidState> universalcraft$stateCache();
}
