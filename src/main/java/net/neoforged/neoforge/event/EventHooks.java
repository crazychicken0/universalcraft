package net.neoforged.neoforge.event;

import dev.universalcraft.api.UBlockState;
import dev.universalcraft.api.UEntity;
import dev.universalcraft.api.UEvents;
import dev.universalcraft.api.ULevel;
import dev.universalcraft.api.UPlacedBlock;
import dev.universalcraft.api.UPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.util.BlockSnapshot;

import java.util.List;

/** The NeoForge hooks of the block and crop events, for mods that call them. */
public final class EventHooks {
    private EventHooks() {
    }

    public static boolean canEntityGrief(ServerLevel level, @org.jetbrains.annotations.Nullable Entity entity) {
        ULevel handle = (ULevel) (Object) level;
        boolean rule = UEvents.host().mobGriefingRule(handle);
        if (entity == null) return rule;
        return UEvents.post(new dev.universalcraft.api.UMobGriefingEvent(handle, (UEntity) (Object) entity, rule)).allowed();
    }

    /** True if a listener cancelled the placement. */
    public static boolean onBlockPlace(@org.jetbrains.annotations.Nullable Entity entity, BlockSnapshot snapshot, Direction direction) {
        return onPlace(entity, List.of(snapshot), direction);
    }

    public static boolean onMultiBlockPlace(@org.jetbrains.annotations.Nullable Entity entity, List<BlockSnapshot> snapshots, Direction direction) {
        return onPlace(entity, snapshots, direction);
    }

    private static boolean onPlace(Entity entity, List<BlockSnapshot> snapshots, Direction direction) {
        BlockSnapshot first = snapshots.get(0);
        BlockState against = first.getLevel().getBlockState(first.getPos().relative(direction.getOpposite()));
        List<UPlacedBlock> blocks = snapshots.stream().map(s -> new UPlacedBlock((UPos) (Object) s.getPos().immutable(), (UBlockState) (Object) s.getState(),
                (UBlockState) (Object) s.getCurrentState(), s.getFlags())).toList();
        return UEvents.post(new dev.universalcraft.api.UBlockPlaceEvent((ULevel) (Object) first.getLevel(), blocks, (UBlockState) (Object) against,
                (UEntity) (Object) entity)).cancelled();
    }

    public static net.neoforged.neoforge.event.level.BlockEvent.NeighborNotifyEvent onNeighborNotify(
            net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, BlockState state,
            java.util.EnumSet<Direction> notifiedSides, boolean forceRedstoneUpdate) {
        var event = new net.neoforged.neoforge.event.level.BlockEvent.NeighborNotifyEvent(level, pos, state, notifiedSides, forceRedstoneUpdate);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);
        return event;
    }
}
