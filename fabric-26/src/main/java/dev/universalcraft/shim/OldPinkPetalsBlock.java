package dev.universalcraft.shim;

import net.minecraft.world.level.block.FlowerBedBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** PinkPetalsBlock is FlowerBedBlock now, which is also told how tall it stands: 3 pixels, as pink petals. */
public class OldPinkPetalsBlock extends FlowerBedBlock {
    public OldPinkPetalsBlock(BlockBehaviour.Properties properties) {
        super(properties, 3);
    }
}