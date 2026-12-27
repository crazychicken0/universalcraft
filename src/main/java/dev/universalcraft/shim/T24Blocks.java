package dev.universalcraft.shim;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LightEngine;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

/** tinkers24: block and map members older mods use. */
public final class T24Blocks {
    private T24Blocks() {
    }

    /** The old form also took the level and positions, which the game no longer asks the states with. */
    public static int lightBlockInto(BlockGetter level, BlockState from, BlockPos fromPos, BlockState to, BlockPos toPos, Direction direction, int block) {
        return LightEngine.getLightBlockInto(from, to, direction, block);
    }

    public static Packet<?> mapUpdatePacket(MapItemSavedData data, int map, Player player) {
        return data.getUpdatePacket(new MapId(map), player);
    }

    public static ServerLevel serverLevel(Level level) {
        return (ServerLevel) level;
    }

    public static ServerPlayer serverPlayer(Player player) {
        return (ServerPlayer) player;
    }
}