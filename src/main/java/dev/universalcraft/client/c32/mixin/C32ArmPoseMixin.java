package dev.universalcraft.client.c32.mixin;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forge's PlayerRenderer.getArmPose: where the game settles on the plain ITEM pose (no use animation, no charged
 * crossbow), the item's IClientItemExtensions.getArmPose is asked first, and its answer is taken unless null.
 */
@Mixin(AvatarRenderer.class)
abstract class C32ArmPoseMixin {
    @Inject(method = "getArmPose(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/client/model/HumanoidModel$ArmPose;",
            at = @At("RETURN"), cancellable = true)
    private static void universalcraft$forgeArmPose(Avatar avatar, ItemStack stack, InteractionHand hand, CallbackInfoReturnable<HumanoidModel.ArmPose> cir) {
        if (cir.getReturnValue() != HumanoidModel.ArmPose.ITEM || stack.isEmpty()) return;
        IClientItemExtensions extensions = IClientItemExtensions.of(stack);
        if (extensions == IClientItemExtensions.DEFAULT) return;
        HumanoidModel.ArmPose pose = extensions.getArmPose(avatar, hand, stack);
        if (pose != null) cir.setReturnValue(pose);
    }
}
