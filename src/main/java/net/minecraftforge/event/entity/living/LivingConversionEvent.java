package net.minecraftforge.event.entity.living;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.Cancelable;

/** A living entity turning into another kind, such as a villager into a zombie villager. */
public class LivingConversionEvent extends LivingEvent {
    public LivingConversionEvent(LivingEntity entity) {
        super(entity);
    }

    /** Before it happens; cancelling keeps the entity as it is. */
    @Cancelable
    public static class Pre extends LivingConversionEvent {
        private final EntityType<? extends LivingEntity> outcome;

        public Pre(LivingEntity entity, EntityType<? extends LivingEntity> outcome) {
            super(entity);
            this.outcome = outcome;
        }

        public EntityType<? extends LivingEntity> getOutcome() {
            return outcome;
        }
    }

    public static class Post extends LivingConversionEvent {
        private final LivingEntity outcome;

        public Post(LivingEntity entity, LivingEntity outcome) {
            super(entity);
            this.outcome = outcome;
        }

        public LivingEntity getOutcome() {
            return outcome;
        }
    }
}