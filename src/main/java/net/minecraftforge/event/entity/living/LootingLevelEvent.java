package net.minecraftforge.event.entity.living;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Forge's LootingLevelEvent: asked for the looting level that applies as an entity's loot is rolled (ForgeHooks.
 * getLootingLevel, from the loot functions and conditions that read looting: dev.universalcraft.forge.T9Looting).
 * Listeners may change the level. Not cancelable.
 */
public class LootingLevelEvent extends LivingEvent {
    @Nullable
    private final DamageSource damageSource;
    private int lootingLevel;

    public LootingLevelEvent(LivingEntity entity, @Nullable DamageSource damageSource, int lootingLevel) {
        super(entity);
        this.damageSource = damageSource;
        this.lootingLevel = lootingLevel;
    }

    @Nullable
    public DamageSource getDamageSource() {
        return damageSource;
    }

    public int getLootingLevel() {
        return lootingLevel;
    }

    public void setLootingLevel(int lootingLevel) {
        this.lootingLevel = lootingLevel;
    }
}
