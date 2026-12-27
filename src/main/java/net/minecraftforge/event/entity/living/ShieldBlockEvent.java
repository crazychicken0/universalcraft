package net.minecraftforge.event.entity.living;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.Cancelable;

/**
 * Forge's event as a living entity blocks damage with the item it holds up (tinkers8's T8ShieldMixin, through
 * ForgeHooks.onShieldBlock). The damage the item would block today is the original blocked damage; listeners lower it,
 * spare the item, or cancel the block (the damage then is not blocked at all).
 */
@Cancelable
public class ShieldBlockEvent extends LivingEvent {
    private final DamageSource source;
    private final float originalBlocked;
    private float dmgBlocked;
    private boolean shieldTakesDamage = true;

    public ShieldBlockEvent(LivingEntity blocker, DamageSource source, float blocked) {
        super(blocker);
        this.source = source;
        this.originalBlocked = blocked;
        this.dmgBlocked = blocked;
    }

    public DamageSource getDamageSource() { return source; }
    public float getOriginalBlockedDamage() { return originalBlocked; }
    public float getBlockedDamage() { return dmgBlocked; }
    public boolean shieldTakesDamage() { return shieldTakesDamage; }
    public void setBlockedDamage(float blocked) { this.dmgBlocked = Math.max(0, Math.min(blocked, originalBlocked)); }
    public void setShieldTakesDamage(boolean damage) { this.shieldTakesDamage = damage; }
}