package dev.universalcraft.shim;

import net.minecraft.util.ColorRGBA;
import net.minecraft.world.level.block.ColoredFallingBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** GravelBlock, which is a ColoredFallingBlock with gravel's dust colour now. */
public class OldGravelBlock extends ColoredFallingBlock {
    public OldGravelBlock(BlockBehaviour.Properties properties) {
        super(new ColorRGBA(-8356741), properties);
    }
}