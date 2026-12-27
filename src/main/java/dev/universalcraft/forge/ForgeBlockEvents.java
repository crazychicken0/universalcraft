package dev.universalcraft.forge;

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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.entity.EntityMobGriefingEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.Event;

import java.util.ArrayList;
import java.util.List;

/**
 * The Forge 1.20.1 frontend of the universal block and crop events: each is turned into Forge's event, posted on Forge's
 * bus, and its answer copied back. No mixins and nothing that depends on the game version the server runs.
 */
public final class ForgeBlockEvents implements ModInitializer {
    private static boolean heard(Class<? extends Event> type) {
        return MinecraftForge.EVENT_BUS instanceof ForgeEventBus bus && bus.hears(type);
    }

    @Override
    public void onInitialize() {
        UEvents.listen(UBlockBreakEvent.class, () -> heard(BlockEvent.BreakEvent.class), ForgeBlockEvents::breaking);
        UEvents.listen(UBlockPlaceEvent.class, () -> heard(BlockEvent.EntityPlaceEvent.class) || heard(BlockEvent.EntityMultiPlaceEvent.class), ForgeBlockEvents::placing);
        UEvents.listen(UCropGrowPreEvent.class, () -> heard(BlockEvent.CropGrowEvent.Pre.class), ForgeBlockEvents::growing);
        UEvents.listen(UCropGrowPostEvent.class, () -> heard(BlockEvent.CropGrowEvent.Post.class), ForgeBlockEvents::grown);
        UEvents.listen(UMobGriefingEvent.class, () -> heard(EntityMobGriefingEvent.class), ForgeBlockEvents::griefing);
    }

    private static void breaking(UBlockBreakEvent u) {
        BlockEvent.BreakEvent event = new BlockEvent.BreakEvent((Level) (Object) u.level(), (BlockPos) (Object) u.pos(),
                (BlockState) (Object) u.state(), (Player) (Object) u.player());
        event.setExpToDrop(u.experience());
        event.setCanceled(u.cancelled());
        MinecraftForge.EVENT_BUS.post(event);
        u.setCancelled(event.isCanceled());
        u.setExperience(event.getExpToDrop());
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
        MinecraftForge.EVENT_BUS.post(event);
        u.setCancelled(event.isCanceled());
    }

    private static void growing(UCropGrowPreEvent u) {
        BlockEvent.CropGrowEvent.Pre event = new BlockEvent.CropGrowEvent.Pre((Level) (Object) u.level(), (BlockPos) (Object) u.pos(), (BlockState) (Object) u.state());
        event.setResult(switch (u.decision()) {
            case ALLOW -> Event.Result.ALLOW;
            case DENY -> Event.Result.DENY;
            case DEFAULT -> Event.Result.DEFAULT;
        });
        MinecraftForge.EVENT_BUS.post(event);
        u.setDecision(decision(event.getResult()));
    }

    private static void grown(UCropGrowPostEvent u) {
        MinecraftForge.EVENT_BUS.post(new BlockEvent.CropGrowEvent.Post((Level) (Object) u.level(), (BlockPos) (Object) u.pos(),
                (BlockState) (Object) u.originalState(), (BlockState) (Object) u.state()));
    }

    private static void griefing(UMobGriefingEvent u) {
        EntityMobGriefingEvent event = new EntityMobGriefingEvent((Entity) (Object) u.entity());
        event.setResult(switch (u.decision()) {
            case ALLOW -> Event.Result.ALLOW;
            case DENY -> Event.Result.DENY;
            case DEFAULT -> Event.Result.DEFAULT;
        });
        MinecraftForge.EVENT_BUS.post(event);
        u.setDecision(decision(event.getResult()));
    }

    private static Decision decision(Event.Result result) {
        return result == Event.Result.ALLOW ? Decision.ALLOW : result == Event.Result.DENY ? Decision.DENY : Decision.DEFAULT;
    }
}