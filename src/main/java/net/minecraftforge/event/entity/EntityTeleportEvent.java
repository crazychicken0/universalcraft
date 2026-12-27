package net.minecraftforge.event.entity;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.Cancelable;

/**
 * Before an entity teleports; listeners may move the target or cancel. UniversalCraft posts the nested kinds where
 * Forge did (dev.universalcraft.forge.mixin5): endermen and shulkers, ender pearls landing for players, chorus fruit,
 * and the tp and spreadplayers commands. Mods post their own subclasses.
 */
@Cancelable
public class EntityTeleportEvent extends EntityEvent {
    protected double targetX;
    protected double targetY;
    protected double targetZ;

    public EntityTeleportEvent(Entity entity, double targetX, double targetY, double targetZ) {
        super(entity);
        this.targetX = targetX;
        this.targetY = targetY;
        this.targetZ = targetZ;
    }

    public double getTargetX() { return targetX; }
    public void setTargetX(double targetX) { this.targetX = targetX; }
    public double getTargetY() { return targetY; }
    public void setTargetY(double targetY) { this.targetY = targetY; }
    public double getTargetZ() { return targetZ; }
    public void setTargetZ(double targetZ) { this.targetZ = targetZ; }

    public Vec3 getTarget() {
        return new Vec3(targetX, targetY, targetZ);
    }

    public double getPrevX() { return getEntity().getX(); }
    public double getPrevY() { return getEntity().getY(); }
    public double getPrevZ() { return getEntity().getZ(); }

    public Vec3 getPrev() {
        return getEntity().position();
    }

    /** /tp and /teleport. */
    @Cancelable
    public static class TeleportCommand extends EntityTeleportEvent {
        public TeleportCommand(Entity entity, double targetX, double targetY, double targetZ) {
            super(entity, targetX, targetY, targetZ);
        }
    }

    /** /spreadplayers, for each entity it moves. */
    @Cancelable
    public static class SpreadPlayersCommand extends EntityTeleportEvent {
        public SpreadPlayersCommand(Entity entity, double targetX, double targetY, double targetZ) {
            super(entity, targetX, targetY, targetZ);
        }
    }

    /** An enderman or shulker teleporting itself. */
    @Cancelable
    public static class EnderEntity extends EntityTeleportEvent {
        private final LivingEntity entityLiving;

        public EnderEntity(LivingEntity entity, double targetX, double targetY, double targetZ) {
            super(entity, targetX, targetY, targetZ);
            this.entityLiving = entity;
        }

        public LivingEntity getEntityLiving() {
            return entityLiving;
        }
    }

    /** A player's ender pearl landing; the damage the player takes can be changed. */
    @Cancelable
    public static class EnderPearl extends EntityTeleportEvent {
        private final ServerPlayer player;
        private final ThrownEnderpearl pearlEntity;
        private float attackDamage;
        private final HitResult hitResult;

        public EnderPearl(ServerPlayer entity, double targetX, double targetY, double targetZ, ThrownEnderpearl pearlEntity, float attackDamage, HitResult hitResult) {
            super(entity, targetX, targetY, targetZ);
            this.pearlEntity = pearlEntity;
            this.player = entity;
            this.attackDamage = attackDamage;
            this.hitResult = hitResult;
        }

        public ThrownEnderpearl getPearlEntity() { return pearlEntity; }
        public ServerPlayer getPlayer() { return player; }
        public HitResult getHitResult() { return hitResult; }
        public float getAttackDamage() { return attackDamage; }
        public void setAttackDamage(float attackDamage) { this.attackDamage = attackDamage; }
    }

    /** Eating chorus fruit, for each place tried. */
    @Cancelable
    public static class ChorusFruit extends EntityTeleportEvent {
        private final LivingEntity entityLiving;

        public ChorusFruit(LivingEntity entity, double targetX, double targetY, double targetZ) {
            super(entity, targetX, targetY, targetZ);
            this.entityLiving = entity;
        }

        public LivingEntity getEntityLiving() {
            return entityLiving;
        }
    }
}
