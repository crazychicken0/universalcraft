package dev.universalcraft.shim;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** FarmlandBlock as it was made before 26.1, when it could only turn back into dirt. */
public class C27Farmland extends FarmlandBlock {
    public C27Farmland(BlockBehaviour.Properties properties) {
        super(Blocks.DIRT, properties);
    }
}