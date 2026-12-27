package dev.universalcraft.neo;

import dev.universalcraft.api.Decision;
import dev.universalcraft.api.UBlockBreakEvent;
import dev.universalcraft.api.UBlockPlaceEvent;
import dev.universalcraft.api.UCropGrowPostEvent;
import dev.universalcraft.api.UCropGrowPreEvent;
import dev.universalcraft.api.UEvents;
import dev.universalcraft.api.UMobGriefingEvent;
import dev.universalcraft.api.UPlacedBlock;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.Event;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.entity.EntityMobGriefingEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * The NeoForge frontend of the universal block and crop events: each is turned into NeoForge's event, posted on
 * NeoForge's bus, and its answer copied back. No mixins and nothing that depends on the game version the server runs.
 * NeoForge's BreakEvent carries no experience (it has BlockDropsEvent for that, which is not part of this).
 */
public final class NeoBlockEvents implements ModInitializer {
    private static boolean heard(Class<? extends Event> type) {
        return NeoForge.EVENT_BUS instanceof NeoEventBus bus && bus.hears(type);
    }

    @Override
    public void onInitialize() {
        UEvents.listen(UBlockBreakEvent.class, () -> heard(BlockEvent.BreakEvent.class), NeoBlockEvents::breaking);
        UEvents.listen(UBlockPlaceEvent.class, () -> heard(BlockEvent.EntityPlaceEvent.class) || heard(BlockEvent.EntityMultiPlaceEvent.class), NeoBlockEvents::placing);
        UEvents.listen(UCropGrowPreEvent.class, () -> heard(CropGrowEvent.Pre.class), NeoBlockEvents::growing);
        UEvents.listen(UCropGrowPostEvent.class, () -> heard(CropGrowEvent.Post.class), NeoBlockEvents::grown);
        UEvents.listen(UMobGriefingEvent.class, () -> heard(EntityMobGriefingEvent.class), NeoBlockEvents::griefing);
    }

    private static void breaking(UBlockBreakEvent u) {
        BlockEvent.BreakEvent event = new BlockEvent.BreakEvent((Level) (Object) u.level(), (BlockPos) (Object) u.pos(),
                (BlockState) (Object) u.state(), (Player) (Object) u.player());
        event.setCanceled(u.cancelled());
        NeoForge.EVENT_BUS.post(event);
        u.setCancelled(event.isCanceled());
    }

    private static void placing(UBlockPlaceEvent u) {
        LevelAccessor level = (LevelAccessor) (Object) u.level();
        if (!(level instanceof net.minecraft.world.level.ServerLevelAccessor server)) return;
        List<BlockSnapshot> snapshots = new ArrayList<>();
        for (UPlacedBlock b : u.blocks()) {
            snapshots.add(BlockSnapshot.of(server.getLevel().dimension(), level, (BlockPos) (Object) b.pos(), (BlockState) (Object) b.replaced(), b.flags()));
        }
        BlockState against = (BlockState) (Object) u.against();
        Entity entity = (Entity) (Object) u.entity();
        BlockEvent.EntityPlaceEvent event = snapshots.size() == 1 ? new BlockEvent.EntityPlaceEvent(snapshots.get(0), against, entity)
                : new BlockEvent.EntityMultiPlaceEvent(snapshots, against, entity);
        event.setCanceled(u.cancelled());
        NeoForge.EVENT_BUS.post(event);
        u.setCancelled(event.isCanceled());
    }

    private static void growing(UCropGrowPreEvent u) {
        CropGrowEvent.Pre event = new CropGrowEvent.Pre((Level) (Object) u.level(), (BlockPos) (Object) u.pos(), (BlockState) (Object) u.state());
        event.setResult(switch (u.decision()) {
            case ALLOW -> CropGrowEvent.Pre.Result.GROW;
            case DENY -> CropGrowEvent.Pre.Result.DO_NOT_GROW;
            case DEFAULT -> CropGrowEvent.Pre.Result.DEFAULT;
        });
        NeoForge.EVENT_BUS.post(event);
        u.setDecision(switch (event.getResult()) {
            case GROW -> Decision.ALLOW;
            case DO_NOT_GROW -> Decision.DENY;
            case DEFAULT -> Decision.DEFAULT;
        });
    }

    private static void grown(UCropGrowPostEvent u) {
        NeoForge.EVENT_BUS.post(new CropGrowEvent.Post((Level) (Object) u.level(), (BlockPos) (Object) u.pos(),
                (BlockState) (Object) u.originalState(), (BlockState) (Object) u.state()));
    }

    private static void griefing(UMobGriefingEvent u) {
        if (!((Object) u.level() instanceof ServerLevel level)) return;
        EntityMobGriefingEvent event = new EntityMobGriefingEvent(level, (Entity) (Object) u.entity());
        if (u.decision() != Decision.DEFAULT) event.setCanGrief(u.allowed());
        boolean before = event.canGrief();
        NeoForge.EVENT_BUS.post(event);
        // NeoForge has no "no opinion" answer: unchanged means none.
        if (event.canGrief() != before) u.setDecision(event.canGrief() ? Decision.ALLOW : Decision.DENY);
    }
}