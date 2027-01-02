package net.neoforged.neoforge.event.level;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.common.util.BlockSnapshot;

/** NeoForge's block events: those UniversalCraft posts (dev.universalcraft.neo.NeoBlockEvents). */
public abstract class BlockEvent extends Event {
    private final LevelAccessor level;
    private final BlockPos pos;
    private final BlockState state;

    public BlockEvent(LevelAccessor level, BlockPos pos, BlockState state) {
        this.level = level;
        this.pos = pos;
        this.state = state;
    }

    public LevelAccessor getLevel() {
        return level;
    }

    public BlockPos getPos() {
        return pos;
    }

    public BlockState getState() {
        return state;
    }

    /** A player about to break a block on the server; cancelling keeps the block. */
    public static class BreakEvent extends BlockEvent implements ICancellableEvent {
        private final Player player;

        public BreakEvent(Level level, BlockPos pos, BlockState state, Player player) {
            super(level, pos, state);
            this.player = player;
        }

        public Player getPlayer() {
            return player;
        }
    }

    /** An entity placed a block; cancelling undoes it. */
    public static class EntityPlaceEvent extends BlockEvent implements ICancellableEvent {
        private final Entity entity;
        private final BlockSnapshot blockSnapshot;
        private final BlockState placedBlock;
        private final BlockState placedAgainst;

        public EntityPlaceEvent(BlockSnapshot blockSnapshot, BlockState placedAgainst, @org.jetbrains.annotations.Nullable Entity entity) {
            super(blockSnapshot.getLevel(), blockSnapshot.getPos(), blockSnapshot.getCurrentState());
            this.entity = entity;
            this.blockSnapshot = blockSnapshot;
            this.placedBlock = blockSnapshot.getCurrentState();
            this.placedAgainst = placedAgainst;
        }

        @org.jetbrains.annotations.Nullable
        public Entity getEntity() {
            return entity;
        }

        public BlockSnapshot getBlockSnapshot() {
            return blockSnapshot;
        }

        public BlockState getPlacedBlock() {
            return placedBlock;
        }

        public BlockState getPlacedAgainst() {
            return placedAgainst;
        }
    }

    /** A placement of more than one block at once. */
    public static class EntityMultiPlaceEvent extends EntityPlaceEvent {
        private final java.util.List<BlockSnapshot> blockSnapshots;

        public EntityMultiPlaceEvent(java.util.List<BlockSnapshot> blockSnapshots, BlockState placedAgainst,
                                     @org.jetbrains.annotations.Nullable Entity entity) {
            super(blockSnapshots.get(0), placedAgainst, entity);
            this.blockSnapshots = java.util.List.copyOf(blockSnapshots);
        }

        public java.util.List<BlockSnapshot> getReplacedBlockSnapshots() {
            return blockSnapshots;
        }
    }

    /** A block is about to tell its neighbours it changed; cancelling keeps them unaware. */
    public static class NeighborNotifyEvent extends BlockEvent implements ICancellableEvent {
        private final java.util.EnumSet<net.minecraft.core.Direction> notifiedSides;
        private final boolean forceRedstoneUpdate;

        public NeighborNotifyEvent(Level level, BlockPos pos, BlockState state,
                                   java.util.EnumSet<net.minecraft.core.Direction> notifiedSides, boolean forceRedstoneUpdate) {
            super(level, pos, state);
            this.notifiedSides = notifiedSides;
            this.forceRedstoneUpdate = forceRedstoneUpdate;
        }

        public java.util.EnumSet<net.minecraft.core.Direction> getNotifiedSides() {
            return notifiedSides;
        }

        public boolean getForceRedstoneUpdate() {
            return forceRedstoneUpdate;
        }
    }
}
