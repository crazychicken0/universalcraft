package dev.universalcraft.shim;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.util.random.WeightedList;

import java.util.Optional;

/** TreeGrower from before 26.4, where configured feature keys became feature keys and weighted lists. */
public final class W26TreeGrowers {
    private W26TreeGrowers() { }

    public static TreeGrower create(String name, Optional<ResourceKey<?>> megaTree,
                                    Optional<ResourceKey<?>> tree, Optional<ResourceKey<?>> flowers) {
        return new TreeGrower(weighted(tree), weighted(megaTree), weighted(flowers), null);
    }

    private static WeightedList<ResourceKey<Feature>> weighted(Optional<ResourceKey<?>> key) {
        if (key.isEmpty()) return WeightedList.of();
        return WeightedList.of(ResourceKey.create(Registries.FEATURE, key.get().identifier()));
    }
}
