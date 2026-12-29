package dev.universalcraft.legacy;

public class BlockStaticLiquid extends BlockLiquid {
    public BlockStaticLiquid(Material material) {
        super(material);
    }

    BlockStaticLiquid(net.minecraft.world.level.block.Block peer) {
        super(peer);
    }
}
