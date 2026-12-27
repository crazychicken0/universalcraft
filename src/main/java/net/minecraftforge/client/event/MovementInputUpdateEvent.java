package net.minecraftforge.client.event;

import net.minecraft.client.player.ClientInput;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;

/**
 * Forge's MovementInputUpdateEvent on MinecraftForge.EVENT_BUS (tinkers40): the local player's movement keys were just
 * read; listeners change the impulses before the game uses them. Posted by T40InputMixin where Forge posted it, before
 * the slowing while an item is used.
 */
public class MovementInputUpdateEvent extends PlayerEvent {
    private final ClientInput input;

    public MovementInputUpdateEvent(Player player, ClientInput input) {
        super(player);
        this.input = input;
    }

    public ClientInput getInput() {
        return input;
    }
}
