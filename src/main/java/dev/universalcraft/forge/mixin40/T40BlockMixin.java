package dev.universalcraft.forge.mixin40;

import dev.universalcraft.forge.T40BeaconHook;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Block.class)
public abstract class T40BlockMixin implements T40BeaconHook {
    @Override
    public float[] universalcraft$getBeaconColorMultiplier(BlockState state, LevelReader level, BlockPos pos, BlockPos beacon) {
        return null;
    }
}
