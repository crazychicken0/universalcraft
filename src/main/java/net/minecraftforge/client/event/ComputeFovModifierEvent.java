package net.minecraftforge.client.event;

import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.Event;

/**
 * Forge's field of view modifier event, on MinecraftForge.EVENT_BUS: posted by Client27FovMixin where Forge posted it,
 * with the player's modifier from flying, speed and bow drawing, before the game scales it by the FOV effects option
 * (which the game now does in the same method; a scoping player still gets the fixed modifier without the event).
 */
public class ComputeFovModifierEvent extends Event {
    private final Player player;
    private final float fovModifier;
    private float newFovModifier;

    public ComputeFovModifierEvent(Player player, float fovModifier) {
        this.player = player;
        this.fovModifier = fovModifier;
        this.newFovModifier = fovModifier;
    }

    public Player getPlayer() {
        return player;
    }

    public float getFovModifier() {
        return fovModifier;
    }

    public float getNewFovModifier() {
        return newFovModifier;
    }

    public void setNewFovModifier(float newFovModifier) {
        this.newFovModifier = newFovModifier;
    }
}
