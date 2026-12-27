package net.neoforged.neoforge.event.level.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.level.BlockEvent;

/** A plant growing: Pre may force or stop it, Post tells that it grew. */
public abstract class CropGrowEvent extends BlockEvent {
    public CropGrowEvent(Level level, BlockPos pos, BlockState state) {
        super(level, pos, state);
    }

    public static class Pre extends CropGrowEvent {
        private Result result = Result.DEFAULT;

        public Pre(Level level, BlockPos pos, BlockState state) {
            super(level, pos, state);
        }

        public void setResult(Result result) {
            this.result = result;
        }

        public Result getResult() {
            return result;
        }

        public enum Result {
            GROW, DEFAULT, DO_NOT_GROW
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