package net.minecraftforge.event.entity.living;

import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.eventbus.api.Cancelable;

/** Base of Forge's living entity events; the nested ones are posted by UniversalCraft's ForgeLivingEventsMixin. */
public class LivingEvent extends EntityEvent {
    private final LivingEntity livingEntity;

    public LivingEvent(LivingEntity entity) {
        super(entity);
        this.livingEntity = entity;
    }

    @Override
    public LivingEntity getEntity() {
        return livingEntity;
    }

    /** At the start of every living entity's tick, on both sides; cancelling skips the tick. */
    @Cancelable
    public static class LivingTickEvent extends LivingEvent {
        public LivingTickEvent(LivingEntity e) {
            super(e);
        }
    }

    /**
     * How visible a living entity is to an entity looking for it (getVisibilityPercent): listeners multiply the
     * modifier; the game uses it, not below 0 (tinkers10's T10LivingMixin).
     */
    public static class LivingVisibilityEvent extends LivingEvent {
        private double visibilityModifier;
        @org.jetbrains.annotations.Nullable private final net.minecraft.world.entity.Entity lookingEntity;

        public LivingVisibilityEvent(LivingEntity livingEntity, @org.jetbrains.annotations.Nullable net.minecraft.world.entity.Entity lookingEntity, double originalMultiplier) {
            super(livingEntity);
            this.visibilityModifier = originalMultiplier;
            this.lookingEntity = lookingEntity;
        }

        public void modifyVisibility(double mod) {
            visibilityModifier *= mod;
        }

        public double getVisibilityModifier() {
            return visibilityModifier;
        }

        @org.jetbrains.annotations.Nullable
        public net.minecraft.world.entity.Entity getLookingEntity() {
            return lookingEntity;
        }
    }

    /** After a living entity jumps. */
    public static class LivingJumpEvent extends LivingEvent {
        public LivingJumpEvent(LivingEntity e) {
            super(e);
        }
    }
}