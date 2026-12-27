package net.minecraftforge.event.entity.living;

import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.Cancelable;

/**
 * Forge's event for a living entity landing from a fall, posted at the start of LivingEntity.causeFallDamage, on the
 * side that handles the fall (ForgeFallMixin). Cancelling stops the fall damage and what comes with it; the distance
 * and damage multiplier may be changed. The game now keeps the distance as a double; it is given here as a float, as
 * in Forge, and an unchanged distance keeps the game's exact value.
 */
@Cancelable
public class LivingFallEvent extends LivingEvent {
    private float distance;
    private float damageMultiplier;

    public LivingFallEvent(LivingEntity entity, float distance, float damageMultiplier) {
        super(entity);
        this.distance = distance;
        this.damageMultiplier = damageMultiplier;
    }

    public float getDistance() {
        return distance;
    }

    public void setDistance(float distance) {
        this.distance = distance;
    }

    public float getDamageMultiplier() {
        return damageMultiplier;
    }

    public void setDamageMultiplier(float damageMultiplier) {
        this.damageMultiplier = damageMultiplier;
    }
}
