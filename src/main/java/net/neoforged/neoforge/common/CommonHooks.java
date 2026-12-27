package net.neoforged.neoforge.common;

import dev.universalcraft.api.UBlockState;
import dev.universalcraft.api.UEvents;
import dev.universalcraft.api.ULevel;
import dev.universalcraft.api.UPlayer;
import dev.universalcraft.api.UPos;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.level.BlockEvent;

/** The NeoForge hooks of the block and crop events, for mods that call them. */
public final class CommonHooks {
    private CommonHooks() {
    }

    public static boolean canCropGrow(Level level, BlockPos pos, BlockState state, boolean def) {
        return UEvents.post(new dev.universalcraft.api.UCropGrowPreEvent((ULevel) (Object) level, (UPos) (Object) pos.immutable(), (UBlockState) (Object) state, def)).grows();
    }

    public static void fireCropGrowPost(Level level, BlockPos pos, BlockState state) {
        UEvents.post(new dev.universalcraft.api.UCropGrowPostEvent((ULevel) (Object) level, (UPos) (Object) pos.immutable(), (UBlockState) (Object) state,
                (UBlockState) (Object) level.getBlockState(pos)));
    }

    public static BlockEvent.BreakEvent fireBlockBreak(Level level, GameType gameType, ServerPlayer player, BlockPos pos, BlockState state) {
        ItemStack held = player.getMainHandItem();
        boolean refused = !held.isEmpty() && !held.canDestroyBlock(state, level, pos, player) || player.blockActionRestricted(level, pos, gameType);
        dev.universalcraft.api.UBlockBreakEvent result = UEvents.host().breakBlock((ULevel) (Object) level, (UPos) (Object) pos, (UPlayer) (Object) player, refused);
        BlockEvent.BreakEvent event = new BlockEvent.BreakEvent(level, pos, state, player);
        event.setCanceled(result.cancelled());
        return event;
    }
}