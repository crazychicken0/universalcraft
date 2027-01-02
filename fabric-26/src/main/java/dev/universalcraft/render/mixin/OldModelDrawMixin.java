package dev.universalcraft.render.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.Model;
import org.spongepowered.asm.mixin.Mixin;

/** 1.21.1's Model.renderToBuffer without a colour, which mods call on their own models. */
@Mixin(Model.class)
abstract class OldModelDrawMixin {
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay) {
        ((Model<?>) (Object) this).renderToBuffer(pose, buffer, light, overlay, -1);
    }
}