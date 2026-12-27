package net.minecraftforge.event.entity.living;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.Cancelable;

/**
 * Forge's event as a living entity dies, before anything of the death happens; cancelling stops the death (tinkers10's
 * T10LivingMixin at LivingEntity.die, T10PlayerMixin at Player.die and ServerPlayer.die, as Forge's patches do).
 */
@Cancelable
public class LivingDeathEvent extends LivingEvent {
    private final DamageSource source;

    public LivingDeathEvent(LivingEntity entity, DamageSource source) {
        super(entity);
        this.source = source;
    }

    public DamageSource getSource() {
        return source;
    }
}