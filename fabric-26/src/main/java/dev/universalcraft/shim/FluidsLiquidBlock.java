package dev.universalcraft.shim;

import dev.universalcraft.forge.fluids26.FluidsLiquidBlockAccess;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

import java.util.List;
import java.util.function.Supplier;

/**
 * Forge 1.20.1's LiquidBlock on 26.4 (the same as the 1.21.10 class but for 26.4's getSource()/getFlowing(n)), which takes its fluid as a supplier (Forge registers blocks before fluids) and hands it
 * out with getFluid(). Mods' liquid blocks extend this instead (the fluids26 extend rule). UniversalCraft fills fluids
 * before blocks, so the supplier usually answers at once and the block is the game's own from the start. If it cannot
 * answer yet, the block starts on water and takes its real fluid the first time the game asks for its fluid states,
 * which it does for every block when the block registry closes, before any world exists; Forge resolves the supplier
 * as late as that too.
 */
public class FluidsLiquidBlock extends LiquidBlock {
    private Supplier<? extends FlowingFluid> supplier;

    public FluidsLiquidBlock(Supplier<? extends FlowingFluid> fluid, BlockBehaviour.Properties properties) {
        this(fluid, now(fluid), properties);
    }

    public FluidsLiquidBlock(FlowingFluid fluid, BlockBehaviour.Properties properties) {
        super(fluid, properties);
    }

    private FluidsLiquidBlock(Supplier<? extends FlowingFluid> supplier, FlowingFluid now, BlockBehaviour.Properties properties) {
        super(now != null ? now : Fluids.WATER, properties);
        this.supplier = now != null ? null : supplier;
    }

    private static FlowingFluid now(Supplier<? extends FlowingFluid> fluid) {
        try {
            return fluid.get();
        } catch (RuntimeException notYet) {
            return null;
        }
    }

    /** Forge's LiquidBlock.getFluid. */
    public FlowingFluid getFluid() {
        resolve();
        return fluid;
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        resolve();
        return super.getFluidState(state);
    }

    /** Takes the supplied fluid, with the states the game's constructor would have listed for it. */
    private void resolve() {
        Supplier<? extends FlowingFluid> s = supplier;
        if (s == null) return;
        synchronized (this) {
            if (supplier == null) return;
            FlowingFluid f = s.get();
            FluidsLiquidBlockAccess access = (FluidsLiquidBlockAccess) this;
            access.universalcraft$setFluid(f);
            List<FluidState> cache = access.universalcraft$stateCache();
            cache.clear();
            cache.add(f.getSource());
            for (int i = 1; i < 8; i++) cache.add(f.getFlowing(8 - i));
            cache.add(f.getFlowing(8));
            supplier = null;
        }
    }
}
