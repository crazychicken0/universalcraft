package dev.universalcraft.forge.fluids2.mixin;

import dev.universalcraft.forge.fluids2.Fluids2Entity;
import dev.universalcraft.forge.fluids2.ForgeEntityFluids;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.universalcraft.forge.ForgeFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraftforge.fluids.FluidType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forge's pathfinding hooks for Forge mod fluids (its WalkNodeEvaluator patch): a block's own path type asks its fluid's
 * type first ({@code FluidType.getBlockPathType}, "not loggable"), right where the game starts looking at the fluid,
 * and again ("loggable") just before the game's last water test; each neighbour asks its fluid's type for the adjacent
 * path type before the game's own neighbour rules. The game's own fluids and other mods' fluids are left to the game.
 * The same game code exists on 1.21.10 and 26.4.
 */
@Mixin(WalkNodeEvaluator.class)
abstract class Fluids2PathMixin {
    /** An adjacent path type to hand back from checkNeighbourBlocks (set and read on the same thread, same call). */
    @Unique private static final ThreadLocal<PathType> universalcraft$adjacent = new ThreadLocal<>();

    @Inject(method = "getPathTypeFromState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;getFluidState()Lnet/minecraft/world/level/material/FluidState;", ordinal = 0),
            cancellable = true)
    private static void universalcraft$fluidType(BlockGetter level, BlockPos pos, CallbackInfoReturnable<PathType> cir, @Local BlockState state) {
        PathType type = universalcraft$ofFluid(state.getFluidState(), level, pos, false);
        if (type != null) cir.setReturnValue(type);
    }

    @Inject(method = "getPathTypeFromState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/material/FluidState;is(Lnet/minecraft/tags/TagKey;)Z", ordinal = 1),
            cancellable = true)
    private static void universalcraft$loggedFluidType(BlockGetter level, BlockPos pos, CallbackInfoReturnable<PathType> cir, @Local FluidState fluid) {
        PathType type = universalcraft$ofFluid(fluid, level, pos, true);
        if (type != null) cir.setReturnValue(type);
    }

    @Unique
    private static PathType universalcraft$ofFluid(FluidState fluid, BlockGetter level, BlockPos pos, boolean canFluidLog) {
        if (fluid.isEmpty()) return null;
        FluidType type = ForgeFluids.type(fluid.getType());
        return ForgeFluids.isModType(type) ? type.getBlockPathType(fluid, level, pos, null, canFluidLog) : null;
    }

    /**
     * A neighbour holding a Forge mod fluid answers with its type's adjacent path type; with none (null) Forge went on
     * to the game's rules for the block, which a fluid block does not meet. The answer leaves through the game's own
     * "return at once" case (DAMAGE_CAUTIOUS, the same on both targets) and is swapped in on return.
     */
    @WrapOperation(method = "checkNeighbourBlocks", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/pathfinder/PathfindingContext;getPathTypeFromState(III)Lnet/minecraft/world/level/pathfinder/PathType;"))
    private static PathType universalcraft$neighbour(PathfindingContext context, int x, int y, int z, Operation<PathType> original,
                                                     @Local(argsOnly = true) PathType current) {
        BlockPos pos = new BlockPos(x, y, z);
        FluidState fluid = context.getBlockState(pos).getFluidState();
        if (!fluid.isEmpty()) {
            FluidType type = ForgeFluids.type(fluid.getType());
            if (ForgeFluids.isModType(type)) {
                PathType adjacent = type.getAdjacentBlockPathType(fluid, context.level(), pos, null, current);
                if (adjacent == null) return PathType.OPEN;
                universalcraft$adjacent.set(adjacent);
                return PathType.DAMAGE_CAUTIOUS;
            }
        }
        return original.call(context, x, y, z);
    }

    @ModifyReturnValue(method = "checkNeighbourBlocks", at = @At("RETURN"))
    private static PathType universalcraft$adjacentType(PathType type) {
        PathType adjacent = universalcraft$adjacent.get();
        if (adjacent == null) return type;
        universalcraft$adjacent.remove();
        return adjacent;
    }
}
