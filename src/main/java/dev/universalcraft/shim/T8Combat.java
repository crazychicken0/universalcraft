package dev.universalcraft.shim;

import dev.universalcraft.forge.ForgeArrows;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.advancements.critereon.KilledByArrowTrigger;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentTarget;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Collection;

/**
 * tinkers8's shims for 1.20.1 combat API the game dropped (rules in tinkers8.rules): an arrow's own knockback and
 * crossbow flag (kept on the arrow by T8ArrowMixin), a fireball's power vector, the enchantment effects after a hit,
 * the knockback enchantment's level and the killed-by-crossbow trigger.
 */
public final class T8Combat {
    private T8Combat() { }

    // ---- AbstractArrow ----

    /** AbstractArrow.getKnockback(): the knockback set on the arrow (by a bow's Punch, or a mod), added to the weapon's. */
    public static int arrowKnockback(AbstractArrow arrow) {
        return ((ForgeArrows.Arrow) arrow).universalcraft$knockback();
    }

    private static final ThreadLocal<AbstractArrow> SETTING = new ThreadLocal<>();
    private static final ClassValue<Method> SET_KNOCKBACK = new ClassValue<>() {
        @Override
        protected Method computeValue(Class<?> type) {
            for (Class<?> c = type; c != null && c != AbstractArrow.class; c = c.getSuperclass()) {
                for (String name : new String[] {"method_7449", "setKnockback"}) {
                    try {
                        Method m = c.getDeclaredMethod(name, int.class);
                        m.setAccessible(true);
                        return m;
                    } catch (NoSuchMethodException | RuntimeException ignored) { }
                }
            }
            return null;
        }
    };

    /**
     * AbstractArrow.setKnockback(k). A mod's own override of it is called as before (its call to the game's method,
     * which also lands here, then sets the value).
     */
    public static void setArrowKnockback(AbstractArrow arrow, int knockback) {
        Method override = SET_KNOCKBACK.get(arrow.getClass());
        if (override != null && SETTING.get() != arrow) {
            AbstractArrow outer = SETTING.get();
            SETTING.set(arrow);
            try {
                override.invoke(arrow, knockback);
                return;
            } catch (InvocationTargetException e) {
                if (e.getCause() instanceof RuntimeException r) throw r;
                if (e.getCause() instanceof Error r) throw r;
                throw new IllegalStateException(e.getCause());
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            } finally {
                SETTING.set(outer);
            }
        }
        ((ForgeArrows.Arrow) arrow).universalcraft$setKnockback(knockback);
    }

    /** AbstractArrow.shotFromCrossbow(): set by a mod's crossbow, or the arrow was shot from the game's crossbow. */
    public static boolean shotFromCrossbow(AbstractArrow arrow) {
        if (((ForgeArrows.Arrow) arrow).universalcraft$crossbow()) return true;
        ItemStack weapon = arrow.getWeaponItem();
        return weapon != null && weapon.getItem() == Items.CROSSBOW;
    }

    public static void setShotFromCrossbow(AbstractArrow arrow, boolean crossbow) {
        ((ForgeArrows.Arrow) arrow).universalcraft$setCrossbow(crossbow);
    }

    // ---- AbstractHurtingProjectile ----
    // 1.20.1 added a power vector to a fireball's motion each tick; now it is accelerationPower along its motion. The
    // power vector is read as that, and writing it sets the acceleration and turns the motion towards it, speed kept.

    private static Vec3 power(AbstractHurtingProjectile p) {
        Vec3 motion = p.getDeltaMovement();
        return motion.lengthSqr() == 0 ? Vec3.ZERO : motion.normalize().scale(p.accelerationPower);
    }

    private static void setPower(AbstractHurtingProjectile p, Vec3 power) {
        double strength = power.length();
        p.accelerationPower = strength;
        if (strength == 0) return;
        double speed = p.getDeltaMovement().length();
        p.setDeltaMovement(speed == 0 ? power : power.scale(speed / strength));
    }

    public static double xPower(AbstractHurtingProjectile p) {
        return power(p).x;
    }

    public static double yPower(AbstractHurtingProjectile p) {
        return power(p).y;
    }

    public static double zPower(AbstractHurtingProjectile p) {
        return power(p).z;
    }

    public static void setXPower(AbstractHurtingProjectile p, double x) {
        Vec3 v = power(p);
        setPower(p, new Vec3(x, v.y, v.z));
    }

    public static void setYPower(AbstractHurtingProjectile p, double y) {
        Vec3 v = power(p);
        setPower(p, new Vec3(v.x, y, v.z));
    }

    public static void setZPower(AbstractHurtingProjectile p, double z) {
        Vec3 v = power(p);
        setPower(p, new Vec3(v.x, v.y, z));
    }

    // ---- EnchantmentHelper ----

    /** The attack an old call stands for: the attacker's melee hit (the old methods took no damage source). */
    private static DamageSource attack(ServerLevel level, @Nullable Entity attacker) {
        if (attacker instanceof Player player) return level.damageSources().playerAttack(player);
        if (attacker instanceof LivingEntity mob) return level.damageSources().mobAttack(mob);
        return level.damageSources().generic();
    }

    /**
     * EnchantmentHelper.doPostHurtEffects(victim, attacker): the enchantments on what the hurt entity wears answer
     * the hit (Thorns): today's post-attack effects aimed at the victim.
     */
    public static void doPostHurtEffects(@Nullable LivingEntity victim, @Nullable Entity attacker) {
        if (victim == null || !(victim.level() instanceof ServerLevel level)) return;
        EnchantmentHelper.doPostAttackEffectsWithItemSource(level, victim, attack(level, attacker), null);
    }

    /**
     * EnchantmentHelper.doPostDamageEffects(attacker, target): the enchantments of the attacker's weapon act on the
     * target (Bane of Arthropods): today's post-attack effects of the main hand item aimed at the attacker's side.
     */
    public static void doPostDamageEffects(@Nullable LivingEntity attacker, @Nullable Entity target) {
        if (attacker == null || target == null || !(attacker.level() instanceof ServerLevel level)) return;
        ItemStack weapon = attacker.getMainHandItem();
        if (weapon.isEmpty()) return;
        DamageSource source = attack(level, attacker);
        EnchantedItemInUse use = new EnchantedItemInUse(weapon, EquipmentSlot.MAINHAND, attacker);
        for (Object2IntMap.Entry<Holder<Enchantment>> e : weapon.getEnchantments().entrySet()) {
            if (!e.getKey().value().matchingSlot(EquipmentSlot.MAINHAND)) continue;
            e.getKey().value().doPostAttack(level, e.getIntValue(), use, EnchantmentTarget.ATTACKER, target, source);
        }
    }

    /** EnchantmentHelper.getKnockbackBonus(entity): the level of Knockback on its main hand item. */
    public static int knockbackBonus(LivingEntity entity) {
        var lookup = entity.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        return lookup.get(Enchantments.KNOCKBACK)
                .map(h -> entity.getMainHandItem().getEnchantments().getLevel(h)).orElse(0);
    }

    // ---- CriteriaTriggers ----

    /** CriteriaTriggers.KILLED_BY_CROSSBOW: today's killed-by-arrow trigger, told the weapon was a crossbow. */
    public static KilledByArrowTrigger killedByCrossbow() {
        return CriteriaTriggers.KILLED_BY_ARROW;
    }

    /** KilledByCrossbowTrigger.trigger(player, victims), which only crossbows fired. */
    public static void triggerKilledByCrossbow(KilledByArrowTrigger trigger, ServerPlayer player, Collection<Entity> victims) {
        trigger.trigger(player, victims, new ItemStack(Items.CROSSBOW));
    }
}
