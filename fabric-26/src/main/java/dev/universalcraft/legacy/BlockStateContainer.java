package dev.universalcraft.legacy;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

public class BlockStateContainer {
    private final Block block;
    final Property<?>[] properties;

    public BlockStateContainer(Block block, Property<?>[] properties) {
        this.block = block;
        this.properties = properties.clone();
    }

    /** The first value of every property. */
    public BlockState func_177621_b() {
        BlockState state = block.peer.defaultBlockState();
        for (Property<?> p : properties) state = first(state, p);
        return state;
    }

    private static <T extends Comparable<T>> BlockState first(BlockState state, Property<T> property) {
        return state.setValue(property, property.getPossibleValues().get(0));
    }
}
