package dev.universalcraft.client30.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.universalcraft.shim.ClientOldDrawn;
import net.minecraft.client.model.Model;
import net.minecraft.util.ARGB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The game drawing a model of a mod made before 1.21 draws it with the model's own old renderToBuffer (see ClientOldDrawn). */
@Mixin(Model.class)
abstract class Client30ModelMixin {
    @Inject(method = "renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V", at = @At("HEAD"), cancellable = true)
    private void universalcraft$oldModel(PoseStack poseStack, VertexConsumer buffer, int light, int overlay, int color, CallbackInfo ci) {
        if ((Object) this instanceof ClientOldDrawn old) {
            old.renderToBuffer(poseStack, buffer, light, overlay, ARGB.redFloat(color), ARGB.greenFloat(color), ARGB.blueFloat(color), ARGB.alphaFloat(color));
            ci.cancel();
        }
    }
}
