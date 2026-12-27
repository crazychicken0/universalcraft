package dev.universalcraft.shim;

import dev.universalcraft.forge.ForgeFluids;
import dev.universalcraft.forge.fluids26.FluidsFlowingAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.DispensibleContainerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;

import java.util.function.Supplier;

/** Forge 1.20.1's fluid calls that the game lacks on both targets (fluids26.rules). */
public final class FluidsCalls {
    private FluidsCalls() { }

    /** {@code new LiquidBlock(Supplier, Properties)}, Forge's constructor. */
    public static LiquidBlock liquidBlock(Supplier<? extends FlowingFluid> fluid, BlockBehaviour.Properties properties) {
        return new FluidsLiquidBlock(fluid, properties);
    }

    /** {@code new BucketItem(Supplier, Properties)}, Forge's constructor. */
    public static BucketItem bucketItem(Supplier<? extends Fluid> fluid, Item.Properties properties) {
        return new FluidsBucketItem(fluid, properties);
    }

    /** Forge's BucketItem.getFluid on any bucket: its fluid (a Forge-made bucket resolves its supplier first). */
    public static Fluid bucketFluid(BucketItem bucket) {
        return bucket instanceof FluidsBucketItem forge ? forge.getFluid() : bucket.getContent();
    }

    /** Forge's DispensibleContainerItem.emptyContents with the container stack (see fluids26.rules). */
    public static boolean emptyContents(DispensibleContainerItem item, Player player, Level level, BlockPos pos, BlockHitResult hit,
                                        ItemStack container) {
        return item.emptyContents(player, level, pos, hit);
    }

    /** Forge's LiquidBlock.getFluid on any liquid block. */
    public static FlowingFluid liquidFluid(LiquidBlock block) {
        return block instanceof FluidsLiquidBlock forge ? forge.getFluid() : ((dev.universalcraft.forge.fluids26.FluidsLiquidBlockAccess) block).universalcraft$fluid();
    }

    /**
     * Forge's FluidState.canConvertToSource(level, pos): the fluid type decides. The game's own water and lava keep their
     * own rule (the water conversion game rule), which Forge's types for them also follow.
     */
    public static boolean canConvertToSource(FluidState state, Level level, BlockPos pos) {
        Fluid fluid = state.getType();
        FluidType type = ForgeFluids.type(fluid);
        if (!(fluid instanceof ForgeFlowingFluid) && ForgeFluids.isVanilla(type) && fluid instanceof FlowingFluid flowing) {
            return level instanceof ServerLevel server && ((FluidsFlowingAccess) flowing).universalcraft$canConvertToSource(server);
        }
        return type.canConvertToSource(state, level, pos);
    }

    /**
     * Forge's count in getNewLiquid: the horizontal neighbours holding a source of this fluid, reachable through the
     * walls between, whose type lets a source form from them, unless a listener of Forge's CreateFluidSourceEvent
     * (fired for each such source, as Forge's patched game does) decides otherwise.
     */
    public static int convertibleSources(FlowingFluid fluid, ServerLevel level, BlockPos pos, BlockState state) {
        int count = 0;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos at = pos.relative(direction);
            BlockState there = level.getBlockState(at);
            FluidState fluidThere = there.getFluidState();
            if (ForgeFlowingFluid.same(fluidThere.getType(), fluid) && fluidThere.isSource()
                    && FluidsFlowingAccess.universalcraft$canPassThroughWall(direction, level, pos, state, at, there)
                    && net.minecraftforge.event.ForgeEventFactory.canCreateFluidSource(level, at, there, canConvertToSource(fluidThere, level, at))) count++;
        }
        return count;
    }
}
