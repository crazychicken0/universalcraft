package dev.universalcraft.legacy.forge.event.entity.player;

import dev.universalcraft.legacy.Container;
import dev.universalcraft.legacy.forge.fml.common.eventhandler.Event;
import net.minecraft.world.entity.player.Player;

public class PlayerContainerEvent extends Event {
    public static class Close extends PlayerContainerEvent {
        public Container getContainer() {
            return null;
        }

        public Player getEntityPlayer() {
            return null;
        }
    }
}
