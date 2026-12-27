package dev.universalcraft.shim;

import net.minecraft.client.model.HumanoidModel;
import net.minecraftforge.client.IArmPoseTransformer;

/** HumanoidModel.ArmPose.create, Forge's way to add a pose. The game's enum cannot grow: the plain holding pose is used. */
public final class C27Poses {
    private C27Poses() {
    }

    public static HumanoidModel.ArmPose create(String name, boolean twoHanded, IArmPoseTransformer transformer) {
        org.slf4j.LoggerFactory.getLogger("UniversalCraft").warn("The arm pose {} of an old mod is drawn as plain item holding", name);
        return HumanoidModel.ArmPose.ITEM;
    }
}