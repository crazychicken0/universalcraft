package dev.universalcraft.shim;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.WoodType;

/** FenceGateBlock with the constructor Forge added, taking the two sounds; the game takes them from a wood type. */
public class C27FenceGate extends FenceGateBlock {
    public C27FenceGate(WoodType type, BlockBehaviour.Properties properties) {
        super(type, properties);
    }

    /** 1.20.1's order; 26.4 puts the wood type first. */
    public C27FenceGate(BlockBehaviour.Properties properties, WoodType type) {
        super(type, properties);
    }

    public C27FenceGate(BlockBehaviour.Properties properties, SoundEvent open, SoundEvent close) {
        super(new WoodType("universalcraft_gate", WoodType.OAK.setType(), WoodType.OAK.blockSoundSet(),
                WoodType.OAK.hangingSignSoundSet(), close, open), properties);
    }
}