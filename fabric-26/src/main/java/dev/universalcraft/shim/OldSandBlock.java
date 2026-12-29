package dev.universalcraft.shim;

import net.minecraft.util.ColorRGBA;
import net.minecraft.world.level.block.ColoredFallingBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** SandBlock, which is a ColoredFallingBlock now. */
public class OldSandBlock extends ColoredFallingBlock {
    public OldSandBlock(int dustColor, BlockBehaviour.Properties properties) {
        super(new ColorRGBA(dustColor), properties);
    }
}