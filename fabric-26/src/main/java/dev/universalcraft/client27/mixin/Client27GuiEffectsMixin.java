package dev.universalcraft.client27.mixin;

import com.google.common.collect.Ordering;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.universalcraft.client27.ClientEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.Hud;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.client.extensions.common.IClientMobEffectExtensions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

/**
 * The copy for 26.4, where the HUD's effect icons are drawn by Hud.extractEffects. See the 1.21.10 copy. Forge handed
 * renderGuiIcon the Gui, which is the game's Gui still.
 */
@Mixin(Hud.class)
abstract class Client27GuiEffectsMixin {
    @Redirect(method = "extractEffects", at = @At(value = "INVOKE", target = "Lcom/google/common/collect/Ordering;sortedCopy(Ljava/lang/Iterable;)Ljava/util/List;"))
    @SuppressWarnings({"unchecked", "rawtypes"})
    private List universalcraft$visibleInGui(Ordering ordering, Iterable effects) {
        return ClientEffects.visibleInGui(ordering.sortedCopy(effects));
    }

    @WrapOperation(method = "extractEffects", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIIII)V"))
    private void universalcraft$guiIcon(GuiGraphicsExtractor graphics, GuiPipeline pipeline, Identifier sprite, int x, int y, int width, int height, int color,
                                        Operation<Void> original, @Local MobEffectInstance effect, @Local float alpha) {
        if (IClientMobEffectExtensions.of(effect).renderGuiIcon(effect, Minecraft.getInstance().gui, graphics, x - 3, y - 3, 0, alpha)) return;
        original.call(graphics, pipeline, sprite, x, y, width, height, color);
    }
}
