package net.minecraftforge.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;

/** Forge: how a mod's own arm pose moves the arms. Nothing calls it here (see C27Poses). */
@FunctionalInterface
public interface IArmPoseTransformer {
    void applyTransform(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm);
}