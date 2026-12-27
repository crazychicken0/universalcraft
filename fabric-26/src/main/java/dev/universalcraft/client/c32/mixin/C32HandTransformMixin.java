package dev.universalcraft.client.c32.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The 26.4 copy of C32HandTransformMixin, in FirstPersonHandsAndItemsRenderer.submitArmWithItem: the player is the
 * local one (Forge gave the hook minecraft.player too) and the item is submitted from the hand's item render state,
 * as the game's own branch does.
 */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
abstract class C32HandTransformMixin {
    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
    private void universalcraft$forgeHandTransform(PlayerRenderState playerState, FirstPersonHandsAndItemsRenderState state, float partialTick, float pitch,
                                                   InteractionHand hand, float swingProgress, ItemStack stack, float equippedProgress,
                                                   PoseStack poseStack, SubmitNodeCollector collector, int light, CallbackInfo ci) {
        if (state.isScoping || stack.isEmpty() || stack.has(DataComponents.MAP_ID) || stack.is(Items.CROSSBOW)) return;
        IClientItemExtensions extensions = IClientItemExtensions.of(stack);
        LocalPlayer player = Minecraft.getInstance().player;
        if (extensions == IClientItemExtensions.DEFAULT || player == null) return;
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        poseStack.pushPose();
        if (!extensions.applyForgeHandTransform(poseStack, player, arm, stack, partialTick, equippedProgress, swingProgress)) {
            poseStack.popPose();
            return;
        }
        (hand == InteractionHand.MAIN_HAND ? state.mainHandRenderState : state.offHandRenderState).submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
        ci.cancel();
    }
}
