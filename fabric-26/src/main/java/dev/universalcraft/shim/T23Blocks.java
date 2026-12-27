package dev.universalcraft.shim;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** tinkers23 (26.4). */
public final class T23Blocks {
    /** Where 1.20.1's FungusBlock could stand: nylium, mycelium, soul soil, and whatever any plant stands on. */
    private static final TagKey<Block> OLD_FUNGUS_SOIL =
            TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("universalcraft", "old_fungus_soil"));

    private T23Blocks() {
    }

    public static TagKey<Block> fungusSoil(BlockBehaviour.Properties properties, ResourceKey<?> feature, Block support) {
        return OLD_FUNGUS_SOIL;
    }
}