package net.minecraftforge.event.level;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

/** Forge's block events. Break, place and crop events come from the universal layer (dev.universalcraft.forge.ForgeBlockEvents). */
public class BlockEvent extends Event {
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

    /** A player about to break a block on the server; cancelling keeps the block. The experience is what it drops. */
    @Cancelable
    public static class BreakEvent extends BlockEvent {
        private final Player player;
        private int exp;

        public BreakEvent(Level level, BlockPos pos, BlockState state, Player player) {
            super(level, pos, state);
            this.player = player;
        }

        public Player getPlayer() {
            return player;
        }

        public int getExpToDrop() {
            return exp;
        }

        public void setExpToDrop(int exp) {
            this.exp = exp;
        }
    }

    /** An entity placed a block, by hand or through ForgeEventFactory.onBlockPlace; cancelling undoes it. */
    @Cancelable
    public static class EntityPlaceEvent extends BlockEvent {
        private final net.minecraft.world.entity.Entity entity;
        private final net.minecraftforge.common.util.BlockSnapshot blockSnapshot;
        private final BlockState placedBlock;
        private final BlockState placedAgainst;

        public EntityPlaceEvent(net.minecraftforge.common.util.BlockSnapshot blockSnapshot, BlockState placedAgainst, @org.jetbrains.annotations.Nullable net.minecraft.world.entity.Entity entity) {
            super(blockSnapshot.getLevel(), blockSnapshot.getPos(), blockSnapshot.getCurrentBlock());
            this.entity = entity;
            this.blockSnapshot = blockSnapshot;
            this.placedBlock = blockSnapshot.getCurrentBlock();
            this.placedAgainst = placedAgainst;
        }

        @org.jetbrains.annotations.Nullable
        public net.minecraft.world.entity.Entity getEntity() {
            return entity;
        }

        public net.minecraftforge.common.util.BlockSnapshot getBlockSnapshot() {
            return blockSnapshot;
        }

        public BlockState getPlacedBlock() {
            return placedBlock;
        }

        public BlockState getPlacedAgainst() {
            return placedAgainst;
        }
    }

    /**
     * A tool is about to change a block it is used on: an axe stripping or scraping it, a hoe tilling it, a shovel making
     * a path. A mod may give the block it becomes; cancelling keeps the block as it is. Posted for those three tools
     * (dev.universalcraft.forge.ForgeToolUse).
     */
    @Cancelable
    public static class BlockToolModificationEvent extends BlockEvent {
        private final net.minecraft.world.item.context.UseOnContext context;
        private final net.minecraftforge.common.ToolAction toolAction;
        private final boolean simulated;
        private BlockState state;

        public BlockToolModificationEvent(BlockState originalState, net.minecraft.world.item.context.UseOnContext context,
                                          net.minecraftforge.common.ToolAction toolAction, boolean simulate) {
            super(context.getLevel(), context.getClickedPos(), originalState);
            this.context = context;
            this.toolAction = toolAction;
            this.simulated = simulate;
            this.state = originalState;
        }

        @org.jetbrains.annotations.Nullable
        public Player getPlayer() {
            return context.getPlayer();
        }

        public net.minecraft.world.item.ItemStack getHeldItemStack() {
            return context.getItemInHand();
        }

        public net.minecraftforge.common.ToolAction getToolAction() {
            return toolAction;
        }

        public boolean isSimulated() {
            return simulated;
        }

        public net.minecraft.world.item.context.UseOnContext getContext() {
            return context;
        }

        public void setFinalState(@org.jetbrains.annotations.Nullable BlockState finalState) {
            this.state = finalState;
        }

        public BlockState getFinalState() {
            return state;
        }
    }

    /** A placement of more than one block at once, such as a door or a bed. */
    @Cancelable
    public static class EntityMultiPlaceEvent extends EntityPlaceEvent {
        private final java.util.List<net.minecraftforge.common.util.BlockSnapshot> blockSnapshots;

        public EntityMultiPlaceEvent(java.util.List<net.minecraftforge.common.util.BlockSnapshot> blockSnapshots, BlockState placedAgainst,
                                     @org.jetbrains.annotations.Nullable net.minecraft.world.entity.Entity entity) {
            super(blockSnapshots.get(0), placedAgainst, entity);
            this.blockSnapshots = java.util.List.copyOf(blockSnapshots);
        }

        public java.util.List<net.minecraftforge.common.util.BlockSnapshot> getReplacedBlockSnapshots() {
            return blockSnapshots;
        }
    }

    /** A plant growing: Pre may force or stop it (ALLOW, DENY), Post tells that it grew. */
    public static class CropGrowEvent extends BlockEvent {
        public CropGrowEvent(Level level, BlockPos pos, BlockState state) {
            super(level, pos, state);
        }

        @Event.HasResult
        public static class Pre extends CropGrowEvent {
            public Pre(Level level, BlockPos pos, BlockState state) {
                super(level, pos, state);
            }
        }

        public static class Post extends CropGrowEvent {
            private final BlockState originalState;

            public Post(Level level, BlockPos pos, BlockState original, BlockState state) {
                super(level, pos, state);
                this.originalState = original;
            }

            public BlockState getOriginalState() {
                return originalState;
            }
        }
    }

    /**
     * Whether a fluid may form a new source block (tinkers8): ALLOW or DENY overrides the fluid's own answer. Posted
     * through ForgeEventFactory.canCreateFluidSource by fluids that ask it.
     */
    @Event.HasResult
    public static class CreateFluidSourceEvent extends Event {
        private final Level level;
        private final BlockPos pos;
        private final BlockState state;

        public CreateFluidSourceEvent(Level level, BlockPos pos, BlockState state) {
            this.level = level;
            this.pos = pos;
            this.state = state;
        }

        public Level getLevel() {
            return level;
        }

        public BlockPos getPos() {
            return pos;
        }

        public BlockState getState() {
            return state;
        }
    }
}
