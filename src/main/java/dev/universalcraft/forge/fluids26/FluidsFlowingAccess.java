package dev.universalcraft.forge.fluids26;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The game's own source rule and wall test, for Forge's per-neighbour source check (FluidsSourceMixin). */
@Mixin(FlowingFluid.class)
public interface FluidsFlowingAccess {
    @Invoker("canConvertToSource")
    boolean universalcraft$canConvertToSource(ServerLevel level);

    @Invoker("canPassThroughWall")
    static boolean universalcraft$canPassThroughWall(Direction direction, BlockGetter level, BlockPos pos, BlockState state,
                                                    BlockPos neighbourPos, BlockState neighbourState) {
        throw new AssertionError();
    }
}
