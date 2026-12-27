package dev.universalcraft.forge;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;

import java.util.Collection;

/**
 * Forge 1.20.1's ForgeHooks / ForgeEventFactory helpers for the combat and living events, with the same returns, for
 * tinkers10's mixins (dev.universalcraft.forge.mixin10).
 */
public final class T10Living {
    private T10Living() { }

    /** Entity.captureDrops: the item entities an entity's drops go to instead of the level, while not null. */
    public interface Drops {
        Collection<ItemEntity> universalcraft$captureDrops();

        Collection<ItemEntity> universalcraft$captureDrops(Collection<ItemEntity> value);
    }

    /** ForgeHooks.onPlayerAttack / onLivingAttack: false if the attack was cancelled. */
    public static boolean onLivingAttack(LivingEntity entity, DamageSource source, float amount) {
        return !MinecraftForge.EVENT_BUS.post(new LivingAttackEvent(entity, source, amount));
    }

    /** ForgeHooks.onLivingHurt: the amount to hurt, 0 if cancelled. */
    public static float onLivingHurt(LivingEntity entity, DamageSource source, float amount) {
        LivingHurtEvent event = new LivingHurtEvent(entity, source, amount);
        return MinecraftForge.EVENT_BUS.post(event) ? 0 : event.getAmount();
    }

    /** ForgeHooks.onLivingDamage: the damage to take, 0 if cancelled. */
    public static float onLivingDamage(LivingEntity entity, DamageSource source, float amount) {
        LivingDamageEvent event = new LivingDamageEvent(entity, source, amount);
        return MinecraftForge.EVENT_BUS.post(event) ? 0 : event.getAmount();
    }

    /** ForgeHooks.onLivingDeath: true if the death was cancelled. */
    public static boolean onLivingDeath(LivingEntity entity, DamageSource source) {
        return MinecraftForge.EVENT_BUS.post(new LivingDeathEvent(entity, source));
    }

    /** ForgeHooks.onLivingDrops: true if the drops were cancelled. */
    public static boolean onLivingDrops(LivingEntity entity, DamageSource source, Collection<ItemEntity> drops, int lootingLevel, boolean recentlyHit) {
        return MinecraftForge.EVENT_BUS.post(new LivingDropsEvent(entity, source, drops, lootingLevel, recentlyHit));
    }

    /** ForgeEventFactory.getExperienceDrop: the experience to drop, 0 if cancelled. */
    public static int getExperienceDrop(LivingEntity entity, Player attackingPlayer, int originalExperience) {
        LivingExperienceDropEvent event = new LivingExperienceDropEvent(entity, attackingPlayer, originalExperience);
        return MinecraftForge.EVENT_BUS.post(event) ? 0 : event.getDroppedExperience();
    }

    /** ForgeHooks.getEntityVisibilityMultiplier: the visibility, not below 0. */
    public static double getEntityVisibilityMultiplier(LivingEntity entity, Entity lookingEntity, double originalMultiplier) {
        LivingEvent.LivingVisibilityEvent event = new LivingEvent.LivingVisibilityEvent(entity, lookingEntity, originalMultiplier);
        MinecraftForge.EVENT_BUS.post(event);
        return Math.max(0, event.getVisibilityModifier());
    }

    /** The AttackEntityEvent half of ForgeHooks.onPlayerAttackTarget: false if the attack was cancelled. */
    public static boolean onAttackEntity(Player player, Entity target) {
        return !MinecraftForge.EVENT_BUS.post(new AttackEntityEvent(player, target));
    }

    /** ForgeEventFactory.onItemUseStart: the use duration, -1 if cancelled. */
    public static int onItemUseStart(LivingEntity entity, ItemStack item, int duration) {
        LivingEntityUseItemEvent event = new LivingEntityUseItemEvent.Start(entity, item, duration);
        return MinecraftForge.EVENT_BUS.post(event) ? -1 : event.getDuration();
    }

    /** ForgeEventFactory.onItemUseTick: the use time left, -1 if cancelled. */
    public static int onItemUseTick(LivingEntity entity, ItemStack item, int duration) {
        LivingEntityUseItemEvent event = new LivingEntityUseItemEvent.Tick(entity, item, duration);
        return MinecraftForge.EVENT_BUS.post(event) ? -1 : event.getDuration();
    }

    /** ForgeEventFactory.onUseItemStop: true if cancelled. */
    public static boolean onUseItemStop(LivingEntity entity, ItemStack item, int duration) {
        return MinecraftForge.EVENT_BUS.post(new LivingEntityUseItemEvent.Stop(entity, item, duration));
    }

    /** ForgeEventFactory.onItemUseFinish: the stack the hand gets. */
    public static ItemStack onItemUseFinish(LivingEntity entity, ItemStack item, int duration, ItemStack result) {
        LivingEntityUseItemEvent.Finish event = new LivingEntityUseItemEvent.Finish(entity, item, duration, result);
        MinecraftForge.EVENT_BUS.post(event);
        return event.getResultStack();
    }
}