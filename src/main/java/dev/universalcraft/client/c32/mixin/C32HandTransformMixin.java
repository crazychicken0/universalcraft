package dev.universalcraft.client.c32.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Forge's IClientItemExtensions.applyForgeHandTransform in ItemInHandRenderer.renderArmWithItem: for a held item that
 * is not a map or crossbow (those branches come first), the item's extensions may place it themselves; if they do
 * (true), none of the game's use, spin or swing transforms apply and the item is drawn as that branch draws it.
 * Asked only for items whose extensions are not the defaults; on false the game goes on as usual (the pose is
 * restored first). (fabric-26 has its own copy for FirstPersonHandsAndItemsRenderer.)
 */
@Mixin(ItemInHandRenderer.class)
abstract class C32HandTransformMixin {
    @Shadow
    public abstract void renderItem(LivingEntity entity, ItemStack stack, ItemDisplayContext context, PoseStack poseStack, SubmitNodeCollector collector, int light);

    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void universalcraft$forgeHandTransform(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand, float swingProgress,
                                                   ItemStack stack, float equippedProgress, PoseStack poseStack, SubmitNodeCollector collector, int light, CallbackInfo ci) {
        if (player.isScoping() || stack.isEmpty() || stack.has(DataComponents.MAP_ID) || stack.is(Items.CROSSBOW)) return;
        IClientItemExtensions extensions = IClientItemExtensions.of(stack);
        if (extensions == IClientItemExtensions.DEFAULT || Minecraft.getInstance().player == null) return;
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        poseStack.pushPose();
        if (!extensions.applyForgeHandTransform(poseStack, Minecraft.getInstance().player, arm, stack, partialTick, equippedProgress, swingProgress)) {
            poseStack.popPose();
            return;
        }
        renderItem(player, stack, arm == HumanoidArm.RIGHT ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND, poseStack, collector, light);
        poseStack.popPose();
        ci.cancel();
    }
}
