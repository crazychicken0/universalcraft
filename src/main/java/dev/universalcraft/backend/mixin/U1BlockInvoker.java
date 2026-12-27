package dev.universalcraft.backend.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Block.popExperience, for the experience of the block break event. */
@Mixin(Block.class)
public interface U1BlockInvoker {
    @Invoker("popExperience")
    void universalcraft$popExperience(ServerLevel level, BlockPos pos, int amount);
}