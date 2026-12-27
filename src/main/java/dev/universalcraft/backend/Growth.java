package dev.universalcraft.backend;

import dev.universalcraft.api.UBlockState;
import dev.universalcraft.api.UCropGrowPostEvent;
import dev.universalcraft.api.UCropGrowPreEvent;
import dev.universalcraft.api.UEvents;
import dev.universalcraft.api.ULevel;
import dev.universalcraft.api.UPos;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** The crop events, for the growth mixins. */
public final class Growth {
    private Growth() { }

    /** Whether anyone listens before a plant grows; when not, the game is left exactly as it is. */
    public static boolean heard() {
        return UEvents.heard(UCropGrowPreEvent.class);
    }

    public static boolean grows(Level level, BlockPos pos, BlockState state, boolean vanilla) {
        if (!heard()) return vanilla;
        return UEvents.post(new UCropGrowPreEvent((ULevel) (Object) level, (UPos) (Object) pos.immutable(), (UBlockState) (Object) state, vanilla)).grows();
    }

    public static void grown(Level level, BlockPos pos, BlockState original) {
        if (!UEvents.heard(UCropGrowPostEvent.class)) return;
        UEvents.post(new UCropGrowPostEvent((ULevel) (Object) level, (UPos) (Object) pos.immutable(), (UBlockState) (Object) original,
                (UBlockState) (Object) level.getBlockState(pos)));
    }
}