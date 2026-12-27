package dev.universalcraft.shim;

import dev.universalcraft.world.OldBlock;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Blocks, their states and the level around them. */
public final class WorldBlocks {
    private static final ThreadLocal<BlockPos> SOURCE = new ThreadLocal<>();
    private static final ThreadLocal<InsideBlockEffectApplier> INSIDE = new ThreadLocal<>();

    private WorldBlocks() {}

    // Using a block was one method up to 1.20.4

    public static ItemStack held(Player player, InteractionHand hand) { return player.getItemInHand(hand); }

    /** What a player's click on the block does, of its two methods. */
    public static InteractionResult use(BlockBehaviour.BlockStateBase state, Level level, Player player, InteractionHand hand, BlockHitResult hit) {
        return without(state.useItemOn(player.getItemInHand(hand), level, player, hand, hit), (BlockState) state, level, player, hand, hit);
    }

    private static InteractionResult without(InteractionResult r, BlockState state, Level level, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(r instanceof InteractionResult.TryEmptyHandInteraction)) return r;
        return hand == InteractionHand.MAIN_HAND ? state.useWithoutItem(level, player, hit) : InteractionResult.PASS;
    }

    public static InteractionResult superUse(InteractionResult r, BlockBehaviour block, BlockState state, Level level, BlockPos pos, Player player,
                                             InteractionHand hand, BlockHitResult hit) {
        return without(r, state, level, player, hand, hit);
    }

    /** 1.20.5 to 1.21.1 had a result of its own for this, whose default was to go on. */
    public static InteractionResult passToEmptyHand(InteractionResult r) { return r; }

    // Neighbours

    public static void updating(BlockPos source) { SOURCE.set(source); }
    /** Where the update came from. The game no longer says for a single block; then it is the block itself. */
    public static BlockPos source(BlockPos pos) { return SOURCE.get() != null ? SOURCE.get() : pos; }

    public static void neighborChanged(Level level, BlockPos pos, Block block, BlockPos from) { level.neighborChanged(pos, block, null); }
    public static void stateNeighborChanged(BlockBehaviour.BlockStateBase state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
        BlockPos outer = SOURCE.get();
        SOURCE.set(from);
        try {
            state.handleNeighborChanged(level, pos, block, null, moved);
        } finally {
            SOURCE.set(outer);
        }
    }
    public static void updateNeighborsAt(Level level, BlockPos pos, Block block) { level.updateNeighborsAt(pos, block, null); }
    public static void updateNeighborsExcept(Level level, BlockPos pos, Block block, Direction except) { level.updateNeighborsAtExceptFromFacing(pos, block, except, null); }

    /** Every level a block is in can be changed as well; the game only splits what it passes. */
    public static LevelAccessor accessor(LevelReader level) { return (LevelAccessor) level; }
    public static RandomSource random(LevelAccessor level) { return level.getRandom(); }
    public static BlockState updateShape(BlockBehaviour.BlockStateBase state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos from) {
        return state.updateShape(level, level, pos, side, from, neighbor, level.getRandom());
    }

    // Removal

    /**
     * Block.onRemove as the game had it. An old block that overrides it and calls this has the last word on its block
     * entity: once that is gone the game does not drop its contents again.
     */
    public static void onRemove(BlockBehaviour block, BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        if (state.hasBlockEntity() && state.getBlock() != now.getBlock()) level.removeBlockEntity(pos); // = !state.is(now.getBlock()), which 26.4 lacks
    }

    public static void stateOnRemove(BlockBehaviour.BlockStateBase state, Level level, BlockPos pos, BlockState now, boolean moved) {
        ((OldBlock) state.getBlock()).universalcraft$onRemove((BlockState) state, level, pos, now, moved);
        onRemove(state.getBlock(), (BlockState) state, level, pos, now, moved);
        if (level instanceof ServerLevel server) state.affectNeighborsAfterRemoval(server, pos, moved);
    }

    // Entities inside

    /** Keeps the collector for a call of the super method, which old code cannot pass on. */
    public static Entity inside(Entity e, InsideBlockEffectApplier effects) {
        INSIDE.set(effects);
        return e;
    }
    public static InsideBlockEffectApplier effects() { return INSIDE.get() != null ? INSIDE.get() : InsideBlockEffectApplier.NOOP; }
    public static void stateEntityInside(BlockBehaviour.BlockStateBase state, Level level, BlockPos pos, Entity e) {
        state.entityInside(level, pos, e, InsideBlockEffectApplier.NOOP, true);
    }

    // Properties of states that no longer depend on the place

    public static boolean isSolidRender(BlockBehaviour.BlockStateBase s, BlockGetter level, BlockPos pos) { return s.isSolidRender(); }
    public static int getLightBlock(BlockBehaviour.BlockStateBase s, BlockGetter level, BlockPos pos) { return s.getLightBlock(); }
    public static boolean propagatesSkylight(BlockBehaviour.BlockStateBase s, BlockGetter level, BlockPos pos) { return s.propagatesSkylightDown(); }
    public static VoxelShape occlusionShape(BlockBehaviour.BlockStateBase s, BlockGetter level, BlockPos pos) { return s.getOcclusionShape(); }
    public static VoxelShape faceOcclusionShape(BlockBehaviour.BlockStateBase s, BlockGetter level, BlockPos pos, Direction side) { return s.getFaceOcclusionShape(side); }
    public static Vec3 offset(BlockBehaviour.BlockStateBase s, BlockGetter level, BlockPos pos) { return s.getOffset(pos); }
    public static boolean isPathfindable(BlockBehaviour.BlockStateBase s, BlockGetter level, BlockPos pos, net.minecraft.world.level.pathfinder.PathComputationType type) {
        return s.isPathfindable(type);
    }
    /** From no side in particular; the game asks from the side of the comparator and only few blocks look. */
    public static int analogSignal(BlockBehaviour.BlockStateBase s, Level level, BlockPos pos) { return s.getAnalogOutputSignal(level, pos, Direction.NORTH); }
    public static Direction noSide() { return Direction.NORTH; }
    public static ServerLevel server(Level level) { return (ServerLevel) level; }
    /** For code that asks for nowhere: a level with nothing in it. */
    public static BlockGetter nowhere() { return net.minecraft.world.level.EmptyBlockGetter.INSTANCE; }
    public static BlockPos origin() { return BlockPos.ZERO; }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static com.google.common.collect.ImmutableMap valuesOf(java.util.Map values) { return com.google.common.collect.ImmutableMap.copyOf(values); }

    public static String descriptionId(Block b) { return b.getDescriptionId(); }

    // Directions were a property class of their own up to 1.21.1

    public static EnumProperty<Direction> directions(String name, Predicate<Direction> filter) { return EnumProperty.create(name, Direction.class, filter); }
    public static EnumProperty<Direction> allDirections(String name) { return EnumProperty.create(name, Direction.class); }
    public static EnumProperty<Direction> theseDirections(String name, Direction... d) { return EnumProperty.create(name, Direction.class, d); }
    public static EnumProperty<Direction> listedDirections(String name, Collection<Direction> d) { return EnumProperty.create(name, Direction.class, List.copyOf(d)); }
    public static Collection<?> possibleValues(Property<?> p) { return p.getPossibleValues(); }

    // Levels

    private static GameRules defaults;

    /** A client never knew the real rules; it was given the defaults. */
    public static GameRules gameRules(Level level) {
        if (level instanceof ServerLevel s) return s.getGameRules();
        if (defaults == null) defaults = new GameRules(level.enabledFeatures());
        return defaults;
    }

    public static net.minecraft.util.profiling.ProfilerFiller profiler() { return net.minecraft.util.profiling.Profiler.get(); }
    public static net.minecraft.util.profiling.ProfilerFiller levelProfiler(Level level) { return net.minecraft.util.profiling.Profiler.get(); }
    public static int maxLight(BlockGetter level) { return 15; }
    public static int minY(LevelHeightAccessor l) { return l.getMinY(); }
    /** The first height above the world, where getMaxY is the last one in it. */
    public static int maxY(LevelHeightAccessor l) { return l.getMaxY() + 1; }
    public static LevelReader reader(BlockGetter level) { return (LevelReader) level; }
    public static ItemStack cloneStack(Block block, BlockGetter level, BlockPos pos, BlockState state) { return state.getCloneItemStack((LevelReader) level, pos, false); }
    public static ItemStack cloneStackIn(Block block, LevelReader level, BlockPos pos, BlockState state) { return state.getCloneItemStack(level, pos, false); }
    /** Of an override that names the first value above. */
    public static int lastBelow(int above) { return above - 1; }
    public static int minSection(LevelHeightAccessor l) { return l.getMinSectionY(); }
    public static int maxSection(LevelHeightAccessor l) { return l.getMaxSectionY() + 1; }
    public static BlockPos spawn(Level level) { return level.getLevelData().getRespawnData().pos(); }
    public static float spawnAngle(Level level) { return level.getLevelData().getRespawnData().yaw(); }
    public static void randomTickFluid(FluidState s, Level level, BlockPos pos, RandomSource random) {
        if (level instanceof ServerLevel server) s.randomTick(server, pos, random);
    }
    public static void tickFluid(FluidState s, Level level, BlockPos pos) {
        if (level instanceof ServerLevel server) s.tick(server, pos, server.getBlockState(pos));
    }

    /** Item tooltips of blocks, 1.20.1 and 1.21.1: nothing in the game itself had one to add. */
    public static void addLines(List<Component> old, Consumer<Component> out) { old.forEach(out); }
}
