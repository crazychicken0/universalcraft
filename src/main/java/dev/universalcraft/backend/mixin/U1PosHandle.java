package dev.universalcraft.backend.mixin;

import dev.universalcraft.api.UPos;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;

/** BlockPos is a UPos handle. */
@Mixin(BlockPos.class)
abstract class U1PosHandle implements UPos {
}
