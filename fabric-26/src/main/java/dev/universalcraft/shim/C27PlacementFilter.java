package dev.universalcraft.shim;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;

/** The superclass of a mod's placement filter; PlacementFilter is an interface since 26.1. */
public abstract class C27PlacementFilter implements PlacementFilter {
    public C27PlacementFilter() {
    }

    @Override
    public MapCodec<? extends PlacementFilter> codec() {
        return MapCodec.unit(this);
    }
}