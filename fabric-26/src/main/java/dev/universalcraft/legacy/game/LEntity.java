package dev.universalcraft.legacy.game;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

public final class LEntity {
    public static boolean func_184220_m(Entity rider, Entity vehicle) {
        return rider.startRiding(vehicle);
    }

    public static boolean func_184207_aI(Entity entity) {
        return entity.isVehicle();
    }

    public static boolean field_70145_X(Entity entity) {
        return entity.noPhysics;
    }

    public static void field_70145_X_set(Entity entity, boolean noClip) {
        entity.noPhysics = noClip;
    }

    public static double field_70181_x(net.minecraft.world.entity.Entity e) {
        return e.getDeltaMovement().y;
    }

    public static void field_70181_x_set(net.minecraft.world.entity.Entity e, double y) {
        e.setDeltaMovement(e.getDeltaMovement().x, y, e.getDeltaMovement().z);
    }

    public static void func_70024_g(net.minecraft.world.entity.Entity e, double x, double y, double z) {
        e.push(x, y, z);
    }
    public static double field_70165_t(Entity e) {
        return e.getX();
    }

    public static double field_70163_u(Entity e) {
        return e.getY();
    }

    public static double field_70161_v(Entity e) {
        return e.getZ();
    }

    public static float field_70177_z(Entity e) {
        return e.getYRot();
    }

    public static float field_70125_A(Entity e) {
        return e.getXRot();
    }

    public static Level field_70170_p(Entity e) {
        return e.level();
    }

    public static BlockPos func_180425_c(Entity e) {
        return e.blockPosition();
    }

    public static Direction func_174811_aO(Entity e) {
        return e.getDirection();
    }

    public static boolean func_70093_af(Entity e) {
        return e.isShiftKeyDown();
    }

    public static boolean func_70027_ad(Entity e) {
        return e.isOnFire();
    }

    public static void func_70066_B(Entity e) {
        e.clearFire();
    }

    public static void func_70106_y(Entity e) {
        e.discard();
    }

    public static void func_70107_b(Entity e, double x, double y, double z) {
        e.setPos(x, y, z);
    }

    public static float func_70047_e(Entity e) {
        return e.getEyeHeight();
    }

    public static java.util.UUID func_110124_au(Entity e) {
        return e.getUUID();
    }

    public static void func_184185_a(Entity e, net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        e.playSound(sound, volume, pitch);
    }
}
