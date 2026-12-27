package dev.universalcraft.play38.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.universalcraft.shim.V38Armor;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Forge's custom armour models (IClientItemExtensions.getGenericArmorModel) in place of the game's armour pieces. */
@Mixin(HumanoidArmorLayer.class)
public abstract class V38ArmorLayerMixin {
    @Shadow
    private HumanoidModel<?> getArmorModel(HumanoidRenderState state, EquipmentSlot slot) {
        throw new AssertionError();
    }

    @Inject(method = "renderArmorPiece", at = @At("HEAD"), cancellable = true)
    private void universalcraft$armor(PoseStack pose, SubmitNodeCollector collector, ItemStack stack, EquipmentSlot slot, int light,
                                      HumanoidRenderState state, CallbackInfo ci) {
        if (V38Armor.custom(stack) && V38Armor.draw(pose, collector, stack, slot, light, state, getArmorModel(state, slot))) ci.cancel();
    }

    /** An item drawn by its own armour model is not also drawn as an item on the head. */
    @Inject(method = "shouldRender(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;)Z", at = @At("HEAD"), cancellable = true)
    private static void universalcraft$worn(ItemStack stack, EquipmentSlot slot, CallbackInfoReturnable<Boolean> cir) {
        if (V38Armor.custom(stack) && V38Armor.slot(stack) == slot) cir.setReturnValue(true);
    }
}
