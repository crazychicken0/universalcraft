package dev.universalcraft.shim;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Entity calls of tinkers7's rules, for 26.4 (see the 1.21.10 copy). */
public final class T7Entities {
    private T7Entities() { }

    public static void broadcastBreakHand(LivingEntity e, InteractionHand hand) {
        EquipmentSlot slot = hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
        e.onEquippedItemBroken(e.getItemBySlot(slot), slot);
    }

    public static void broadcastBreakSlot(LivingEntity e, EquipmentSlot slot) {
        e.onEquippedItemBroken(e.getItemBySlot(slot), slot);
    }

    /**
     * LivingEntity.knockback(strength, x, z). 26.4 also takes the damage source and damage, which only a few mobs read
     * (a sulfur cube looks at the source's entity); 1.20.1's had neither, so this passes a generic source with no entity.
     */
    public static void knockback(LivingEntity e, double strength, double x, double z) {
        DamageSource none = e.damageSources().generic();
        e.knockback(strength, x, z, none, 0.0F);
    }

    /** Player.sweepAttack(): 1.20.1's sweep particle in front of the player; the sweep's damage was the caller's. */
    public static void sweepAttack(Player p) {
        double dx = -net.minecraft.util.Mth.sin(p.getYRot() * ((float) Math.PI / 180F));
        double dz = net.minecraft.util.Mth.cos(p.getYRot() * ((float) Math.PI / 180F));
        if (p.level() instanceof net.minecraft.server.level.ServerLevel server) {
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.SWEEP_ATTACK, p.getX() + dx, p.getY(0.5D), p.getZ() + dz, 0, dx, 0.0D, dz, 0.0D);
        }
    }
}