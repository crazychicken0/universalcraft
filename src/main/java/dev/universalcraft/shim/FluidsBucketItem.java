package dev.universalcraft.shim;

import dev.universalcraft.forge.fluids26.FluidsBucketItemAccess;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import java.util.function.Supplier;

/**
 * Forge 1.20.1's BucketItem, which takes its fluid as a supplier and hands it out with getFluid(). Mods' buckets
 * extend this instead (the fluids26 extend rule). UniversalCraft fills fluids before items, so the supplier answers at
 * once and the item is the game's own bucket of that fluid. If it cannot answer yet the bucket starts empty and takes
 * its fluid when getFluid() is first asked; the game's own bucket code reads the field directly, so such a bucket
 * would act empty until then, which getFluid() logs once so it does not pass unnoticed.
 */
public class FluidsBucketItem extends BucketItem {
    private Supplier<? extends Fluid> supplier;

    public FluidsBucketItem(Supplier<? extends Fluid> fluid, Item.Properties properties) {
        this(fluid, now(fluid), properties);
    }

    public FluidsBucketItem(Fluid fluid, Item.Properties properties) {
        super(fluid, properties);
    }

    private FluidsBucketItem(Supplier<? extends Fluid> supplier, Fluid now, Item.Properties properties) {
        super(now != null ? now : Fluids.EMPTY, properties);
        this.supplier = now != null ? null : supplier;
    }

    private static Fluid now(Supplier<? extends Fluid> fluid) {
        try {
            return fluid.get();
        } catch (RuntimeException notYet) {
            return null;
        }
    }

    /** Forge's BucketItem.getFluid. */
    public Fluid getFluid() {
        Supplier<? extends Fluid> s = supplier;
        if (s != null) {
            synchronized (this) {
                if (supplier != null) {
                    ((FluidsBucketItemAccess) this).universalcraft$setContent(s.get());
                    supplier = null;
                    org.slf4j.LoggerFactory.getLogger("UniversalCraft").warn("Bucket {} got its fluid only when first asked;"
                            + " until then the game treated it as empty", this);
                }
            }
        }
        return getContent();
    }
}
