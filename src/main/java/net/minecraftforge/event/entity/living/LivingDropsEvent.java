package net.minecraftforge.event.entity.living;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraftforge.eventbus.api.Cancelable;

import java.util.Collection;

/**
 * Forge's event with the item entities a dead living entity drops (loot, equipment, a player's inventory), before they
 * are added to the level. Listeners change the collection; cancelling drops none of them (tinkers10's T10LivingMixin
 * around LivingEntity.dropAllDeathLoot).
 */
@Cancelable
public class LivingDropsEvent extends LivingEvent {
    private final DamageSource source;
    private final Collection<ItemEntity> drops;
    private final int lootingLevel;
    private final boolean recentlyHit;

    public LivingDropsEvent(LivingEntity entity, DamageSource source, Collection<ItemEntity> drops, int lootingLevel, boolean recentlyHit) {
        super(entity);
        this.source = source;
        this.drops = drops;
        this.lootingLevel = lootingLevel;
        this.recentlyHit = recentlyHit;
    }

    public DamageSource getSource() { return source; }
    public Collection<ItemEntity> getDrops() { return drops; }
    public int getLootingLevel() { return lootingLevel; }
    public boolean isRecentlyHit() { return recentlyHit; }
}