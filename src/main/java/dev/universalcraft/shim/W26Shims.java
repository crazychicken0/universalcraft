package dev.universalcraft.shim;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Fireball;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.Vec3;

/** world26: smaller translations of world and entity code (rules in world26.rules). */
public final class W26Shims {
    private W26Shims() { }

    /**
     * The old fireball constructors took the acceleration as three numbers; since 1.20.5 they take it as a vector (and
     * make it the movement, of the same length, 0.1 a tick, as before).
     */
    public static Vec3 vec(double x, double y, double z) {
        return new Vec3(x, y, z);
    }

    /** ResourceLocation(String) of 1.20.4 and older, as a subclass's super call: the namespace of the parsed id (throws if bad). */
    public static String idNamespace(String id) {
        return ResourceLocation.parse(id).getNamespace();
    }

    public static String idPath(String id) {
        return ResourceLocation.parse(id).getPath();
    }

    /** ResourceLocation(String, String) of 1.20.4 and older checked both parts and threw on a bad one. */
    public static String checkedNamespace(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path).getNamespace();
    }

    public static String checkedPath(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path).getPath();
    }

    /**
     * Entity.doEnchantDamageEffects(attacker, target) of 1.20.6 and older ran the target's armour and the attacker's
     * weapon enchantments after a hit. Since 1.21 the game does that with the hit's damage source; for the hits the game
     * itself used this for, that source was: a fireball's from a fireball, an arrow's from an arrow, a mob's or player's own
     * melee attack, anything else thrown by the attacker.
     */
    public static void enchantDamageEffects(Entity self, LivingEntity attacker, Entity target) {
        if (B26Enchant.override(self, attacker, target)) return; // biomes26: the mod's own override, as the old game called it
        if (!(self.level() instanceof ServerLevel level)) return;
        DamageSource source = B26Enchant.pendingSource(self); // the game's own hit, when its override calls super
        if (source != null) EnchantmentHelper.doPostAttackEffects(level, target, source);
        if (source != null) return;
        if (self instanceof Fireball f) source = self.damageSources().fireball(f, attacker);
        else if (self instanceof AbstractArrow a) source = self.damageSources().arrow(a, attacker);
        else if (self == attacker) source = attacker instanceof Player p ? self.damageSources().playerAttack(p) : self.damageSources().mobAttack(attacker);
        else source = self.damageSources().thrown(self, attacker);
        EnchantmentHelper.doPostAttackEffects(level, target, source);
    }
}
