package dev.universalcraft.shim;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * biomes26: mods' overrides of Entity.doEnchantDamageEffects(attacker, target), which the game lost in 1.21 (its call
 * rule is W26Shims.enchantDamageEffects). The old game called it on the entity that hit, with the one it hit for,
 * right after a hit landed; the game now runs EnchantmentHelper.doPostAttackEffects there, with the hit's damage source,
 * whose direct entity is the one that hit and whose causing entity the attacker (B26EnchantmentHelperMixin). A mod's
 * own override is called in its place, as the old game did, and its super call does what the game does now with the
 * same damage source. A mod's own calls of the method reach its override as before.
 */
public final class B26Enchant {
    private B26Enchant() { }

    private record Call(Entity self, DamageSource source) { }

    private static final ThreadLocal<Call> INSIDE = new ThreadLocal<>();

    private static final ClassValue<Method> OVERRIDE = new ClassValue<>() {
        @Override
        protected Method computeValue(Class<?> type) {
            for (Class<?> c = type; c != null && c != Entity.class && !c.getName().startsWith("net.minecraft."); c = c.getSuperclass()) {
                for (String name : new String[] {"method_5723", "doEnchantDamageEffects"}) {
                    try {
                        Method m = c.getDeclaredMethod(name, LivingEntity.class, Entity.class);
                        m.setAccessible(true);
                        return m;
                    } catch (NoSuchMethodException | RuntimeException ignored) { }
                }
            }
            return null;
        }
    };

    /** A mod's call of the old method (W26Shims): its override runs, unless this is that override's own super call. */
    public static boolean override(Entity self, LivingEntity attacker, Entity target) {
        Call in = INSIDE.get();
        if (in != null && in.self == self) return false;
        Method m = OVERRIDE.get(self.getClass());
        if (m == null) return false;
        call(m, self, attacker, target, null);
        return true;
    }

    /** The game's post-attack effects of a hit: the old override of the entity that hit, if it has one, runs instead. */
    public static boolean fromGame(Entity target, DamageSource source) {
        Entity self = source.getDirectEntity();
        if (self == null || !(source.getEntity() instanceof LivingEntity attacker)) return false;
        Call in = INSIDE.get();
        if (in != null && in.self == self) return false;
        Method m = OVERRIDE.get(self.getClass());
        if (m == null) return false;
        call(m, self, attacker, target, source);
        return true;
    }

    /** The damage source of the hit whose override is running on this entity, for its super call; null if none. */
    public static DamageSource pendingSource(Entity self) {
        Call in = INSIDE.get();
        return in != null && in.self == self ? in.source : null;
    }

    private static void call(Method m, Entity self, LivingEntity attacker, Entity target, DamageSource source) {
        Call outer = INSIDE.get();
        INSIDE.set(new Call(self, source));
        try {
            m.invoke(self, attacker, target);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException r) throw r;
            if (e.getCause() instanceof Error r) throw r;
            throw new IllegalStateException(e.getCause());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        } finally {
            INSIDE.set(outer);
        }
    }
}
