package dev.universalcraft.backend.mixin;

import dev.universalcraft.api.UBlockState;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

/** BlockState is a UBlockState handle. */
@Mixin(BlockState.class)
abstract class U1StateHandle implements UBlockState {
}
