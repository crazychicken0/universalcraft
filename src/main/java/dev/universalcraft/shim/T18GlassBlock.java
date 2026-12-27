package dev.universalcraft.shim;

import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** tinkers18: 1.20.1's GlassBlock and AbstractGlassBlock, which TransparentBlock replaced. */
public class T18GlassBlock extends TransparentBlock {
    public T18GlassBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    /** {@code instanceof} either old class: the game's glass is a TransparentBlock. */
    public static boolean isGlass(Object block) {
        return block instanceof TransparentBlock;
    }
}
