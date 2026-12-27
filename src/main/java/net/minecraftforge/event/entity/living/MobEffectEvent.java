package net.minecraftforge.event.entity.living;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;
import org.jetbrains.annotations.Nullable;

/** Forge's mob effect events, posted by tinkers10's T10LivingMixin where Forge's LivingEntity patch posts them. */
public class MobEffectEvent extends LivingEvent {
    @Nullable protected final MobEffectInstance effectInstance;

    public MobEffectEvent(LivingEntity living, MobEffectInstance effectInstance) {
        super(living);
        this.effectInstance = effectInstance;
    }

    @Nullable
    public MobEffectInstance getEffectInstance() {
        return effectInstance;
    }

    /** The effect being removed (removeEffect, removeAllEffects); cancelling keeps it. */
    @Cancelable
    public static class Remove extends MobEffectEvent {
        private final MobEffect effect;

        public Remove(LivingEntity living, MobEffect effect) {
            super(living, active(living, effect));
            this.effect = effect;
        }

        public Remove(LivingEntity living, MobEffectInstance effectInstance) {
            super(living, effectInstance);
            this.effect = effectInstance.getEffect().value();
        }

        public MobEffect getEffect() {
            return effect;
        }

        @Override
        @Nullable
        public MobEffectInstance getEffectInstance() {
            return super.getEffectInstance();
        }

        /** Forge's LivingEntity.getEffect(MobEffect): the entity's active instance of that effect. */
        @Nullable
        private static MobEffectInstance active(LivingEntity living, MobEffect effect) {
            for (MobEffectInstance i : living.getActiveEffects()) if (i.getEffect().value() == effect) return i;
            return null;
        }
    }

    /** Whether an effect may be applied: ALLOW or DENY decide it, DEFAULT leaves it to the game (canBeAffected). */
    @Event.HasResult
    public static class Applicable extends MobEffectEvent {
        public Applicable(LivingEntity living, MobEffectInstance effectInstance) {
            super(living, effectInstance);
        }

        @Override
        public MobEffectInstance getEffectInstance() {
            return super.getEffectInstance();
        }
    }

    /** An effect is being added or updated (addEffect, after the Applicable check). */
    public static class Added extends MobEffectEvent {
        private final MobEffectInstance oldEffectInstance;
        private final Entity source;

        public Added(LivingEntity living, MobEffectInstance oldEffectInstance, MobEffectInstance newEffectInstance, Entity source) {
            super(living, newEffectInstance);
            this.oldEffectInstance = oldEffectInstance;
            this.source = source;
        }

        @Override
        public MobEffectInstance getEffectInstance() {
            return super.getEffectInstance();
        }

        @Nullable
        public MobEffectInstance getOldEffectInstance() {
            return oldEffectInstance;
        }

        @Nullable
        public Entity getEffectSource() {
            return source;
        }
    }

    /** An effect ran out (on the server). */
    public static class Expired extends MobEffectEvent {
        public Expired(LivingEntity living, MobEffectInstance effectInstance) {
            super(living, effectInstance);
        }
    }
}