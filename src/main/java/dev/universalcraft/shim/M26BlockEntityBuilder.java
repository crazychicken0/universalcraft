package dev.universalcraft.shim;

import com.mojang.datafixers.types.Type;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.Arrays;
import java.util.Set;

/**
 * The old BlockEntityType.Builder, removed in 1.21.2 (class rule in delight45.rules), under the names mods use. It only
 * collected the factory and the valid blocks for the constructor, which takes them directly now. The data fixer type
 * was only stored, never read by the game (mods pass null). The 26.4 copy has Mojang's names.
 */
public final class M26BlockEntityBuilder<T extends BlockEntity> {
    private final BlockEntityType.BlockEntitySupplier<? extends T> factory;
    private final Set<Block> validBlocks;

    private M26BlockEntityBuilder(BlockEntityType.BlockEntitySupplier<? extends T> factory, Set<Block> validBlocks) {
        this.factory = factory;
        this.validBlocks = validBlocks;
    }

    /** of */
    public static <T extends BlockEntity> M26BlockEntityBuilder<T> method_20528(BlockEntityType.BlockEntitySupplier<? extends T> factory, Block... blocks) {
        // The old builder took a block named twice.
        return new M26BlockEntityBuilder<>(factory, Set.copyOf(Arrays.asList(blocks)));
    }

    /** build */
    public BlockEntityType<T> method_11034(Type<?> dataType) {
        return new BlockEntityType<>(factory, validBlocks);
    }
}