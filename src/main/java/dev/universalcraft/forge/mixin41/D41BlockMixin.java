package dev.universalcraft.forge.mixin41;

import dev.universalcraft.forge.D41Soil;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

/** Forge's Block.isFertile with Forge's default: wet farmland. Converted mods' soils override it. */
@Mixin(Block.class)
abstract class D41BlockMixin implements D41Soil.Fertile {
    @Override
    public boolean isFertile(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getBlock() instanceof FarmBlock && state.getValue(FarmBlock.MOISTURE) > 0;
    }
}