package dev.universalcraft.backend;

import dev.universalcraft.api.UBlockBreakEvent;
import dev.universalcraft.api.UBlockState;
import dev.universalcraft.api.UEvents;
import dev.universalcraft.api.UHost;
import dev.universalcraft.api.ULevel;
import dev.universalcraft.api.UPlayer;
import dev.universalcraft.api.UPos;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** This game version's side of the universal layer: the services frontends ask for. Its mixins post the events. */
public final class Backend implements ModInitializer, UHost {
    @Override
    public void onInitialize() {
        UEvents.host(this);
    }

    @Override
    public boolean mobGriefingRule(ULevel level) {
        return (Object) level instanceof ServerLevel server && MobRule.mobGriefing(server);
    }

    @Override
    public UBlockBreakEvent breakBlock(ULevel uLevel, UPos uPos, UPlayer uPlayer, boolean refused) {
        Level level = (Level) (Object) uLevel;
        BlockPos pos = (BlockPos) (Object) uPos;
        ServerPlayer player = (ServerPlayer) (Object) uPlayer;
        BlockState state = level.getBlockState(pos);
        UBlockBreakEvent event = new UBlockBreakEvent(uLevel, uPos, (UBlockState) (Object) state, uPlayer);
        event.setCancelled(refused || player.blockActionRestricted(level, pos, player.gameMode.getGameModeForPlayer()));
        if (!UEvents.heard(UBlockBreakEvent.class)) return event;
        // Tell the client the block is gone at once, then hear the listeners.
        if (level.getBlockEntity(pos) == null) player.connection.send(new ClientboundBlockUpdatePacket(pos, level.getFluidState(pos).createLegacyBlock()));
        UEvents.post(event);
        if (event.cancelled()) {
            player.connection.send(new ClientboundBlockUpdatePacket(level, pos));
            BlockEntity be = level.getBlockEntity(pos);
            if (be != null) {
                var packet = be.getUpdatePacket();
                if (packet != null) player.connection.send(packet);
            }
        }
        return event;
    }
}