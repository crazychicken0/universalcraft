package dev.universalcraft.shim;

import com.mojang.datafixers.types.Type;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.Arrays;
import java.util.Set;

/**
 * mantle26 (26.4): the old BlockEntityType.Builder, removed in 1.21.2 (class rule in mantle26-26.rules). It only
 * collected the factory and the valid blocks for the constructor, which takes them directly now. build's data fixer
 * type was only stored, never read by the game (mods pass null), so it is dropped.
 */
public final class M26BlockEntityBuilder<T extends BlockEntity> {
    private final BlockEntityType.BlockEntitySupplier<? extends T> factory;
    private final Set<Block> validBlocks;

    private M26BlockEntityBuilder(BlockEntityType.BlockEntitySupplier<? extends T> factory, Set<Block> validBlocks) {
        this.factory = factory;
        this.validBlocks = validBlocks;
    }

    public static <T extends BlockEntity> M26BlockEntityBuilder<T> of(BlockEntityType.BlockEntitySupplier<? extends T> factory, Block... blocks) {
        // The old builder took a block named twice.
        return new M26BlockEntityBuilder<>(factory, Set.copyOf(Arrays.asList(blocks)));
    }

    public BlockEntityType<T> build(Type<?> dataType) {
        return new BlockEntityType<>(factory, validBlocks);
    }
}
