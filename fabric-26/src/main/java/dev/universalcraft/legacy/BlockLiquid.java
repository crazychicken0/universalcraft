package dev.universalcraft.legacy;

import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

public class BlockLiquid extends Block {
    public static final IntegerProperty field_176367_b = BlockStateProperties.LEVEL;

    public BlockLiquid(Material material) {
        super(material);
    }

    BlockLiquid(net.minecraft.world.level.block.Block peer) {
        super(peer);
    }
}
