package dev.universalcraft.shim;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.player.PlayerModel;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * The pose fields PlayerModel had before 1.21.2, which mods set, read back and restore around drawing an arm. The game
 * poses from its render state now, so these are only remembered. Render thread only.
 */
public final class NeoModelFields {
    private static final class Old {
        float attackTime, swimAmount;
        boolean crouching, riding, young;
        HumanoidModel.ArmPose left = HumanoidModel.ArmPose.EMPTY, right = HumanoidModel.ArmPose.EMPTY;
    }

    private static final Map<PlayerModel, Old> OLD = new WeakHashMap<>();

    private NeoModelFields() {}

    private static Old of(PlayerModel model) {
        return OLD.computeIfAbsent(model, m -> new Old());
    }
    public static float getAttackTime(PlayerModel model) {
        return of(model).attackTime;
    }

    public static void setAttackTime(PlayerModel model, float value) {
        of(model).attackTime = value;
    }

    public static float getSwimAmount(PlayerModel model) {
        return of(model).swimAmount;
    }

    public static void setSwimAmount(PlayerModel model, float value) {
        of(model).swimAmount = value;
    }

    public static boolean getCrouching(PlayerModel model) {
        return of(model).crouching;
    }

    public static void setCrouching(PlayerModel model, boolean value) {
        of(model).crouching = value;
    }

    public static boolean getRiding(PlayerModel model) {
        return of(model).riding;
    }

    public static void setRiding(PlayerModel model, boolean value) {
        of(model).riding = value;
    }

    public static boolean getYoung(PlayerModel model) {
        return of(model).young;
    }

    public static void setYoung(PlayerModel model, boolean value) {
        of(model).young = value;
    }

    public static HumanoidModel.ArmPose getLeftArmPose(PlayerModel model) {
        return of(model).left;
    }

    public static void setLeftArmPose(PlayerModel model, HumanoidModel.ArmPose value) {
        of(model).left = value;
    }

    public static HumanoidModel.ArmPose getRightArmPose(PlayerModel model) {
        return of(model).right;
    }

    public static void setRightArmPose(PlayerModel model, HumanoidModel.ArmPose value) {
        of(model).right = value;
    }
}
