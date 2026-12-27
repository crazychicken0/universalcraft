package net.minecraftforge.event.entity.player;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.Event;

/**
 * Forge's event deciding whether a player's melee attack is a critical hit, posted from Player.attack where the game
 * decides it (ForgeCriticalHitMixin). ALLOW makes it critical, DENY not, DEFAULT keeps the game's choice; a critical
 * hit multiplies the damage by the damage modifier (1.5 by default).
 */
@Event.HasResult
public class CriticalHitEvent extends PlayerEvent {
    private float damageModifier;
    private final float oldDamageModifier;
    private final Entity target;
    private final boolean vanillaCritical;

    public CriticalHitEvent(Player player, Entity target, float damageModifier, boolean vanillaCritical) {
        super(player);
        this.target = target;
        this.damageModifier = damageModifier;
        this.oldDamageModifier = damageModifier;
        this.vanillaCritical = vanillaCritical;
    }

    public Entity getTarget() {
        return target;
    }

    public void setDamageModifier(float mod) {
        this.damageModifier = mod;
    }

    public float getDamageModifier() {
        return damageModifier;
    }

    public float getOldDamageModifier() {
        return oldDamageModifier;
    }

    public boolean isVanillaCritical() {
        return vanillaCritical;
    }
}
