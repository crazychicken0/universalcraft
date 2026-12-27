package dev.universalcraft.client27.mixin;

import com.google.common.collect.Ordering;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import dev.universalcraft.client27.ClientEffects;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.client.extensions.common.IClientMobEffectExtensions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

/**
 * Forge's patch of the HUD's effect icons (Gui.renderEffects): effects not visible in the GUI are skipped before they are
 * counted, and an effect's renderGuiIcon may draw the icon itself, at the background's corner, with the icon's alpha.
 */
@Mixin(Gui.class)
abstract class Client27GuiEffectsMixin {
    @Redirect(method = "renderEffects", at = @At(value = "INVOKE", target = "Lcom/google/common/collect/Ordering;sortedCopy(Ljava/lang/Iterable;)Ljava/util/List;"))
    @SuppressWarnings({"unchecked", "rawtypes"})
    private List universalcraft$visibleInGui(Ordering ordering, Iterable effects) {
        return ClientEffects.visibleInGui(ordering.sortedCopy(effects));
    }

    @WrapOperation(method = "renderEffects", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/ResourceLocation;IIIII)V"))
    private void universalcraft$guiIcon(GuiGraphics graphics, RenderPipeline pipeline, ResourceLocation sprite, int x, int y, int width, int height, int color,
                                        Operation<Void> original, @Local MobEffectInstance effect, @Local float alpha) {
        // The icon is drawn 3 pixels into its background; Forge gave the background's corner.
        if (IClientMobEffectExtensions.of(effect).renderGuiIcon(effect, (Gui) (Object) this, graphics, x - 3, y - 3, 0, alpha)) return;
        original.call(graphics, pipeline, sprite, x, y, width, height, color);
    }
}
