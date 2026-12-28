package dev.universalcraft.legacy.forge.event.world;

import dev.universalcraft.legacy.forge.fml.common.eventhandler.Event;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class BlockEvent extends Event {
    public Level getWorld() {
        return null;
    }

    public BlockPos getPos() {
        return null;
    }

    public static class BreakEvent extends BlockEvent {
        public Player getPlayer() {
            return null;
        }
    }
}
