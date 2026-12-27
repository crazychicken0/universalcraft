package dev.universalcraft.client27.mixin;

import com.google.common.collect.Ordering;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import dev.universalcraft.client27.ClientEffects;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.EffectsInInventory;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.client.extensions.common.IClientMobEffectExtensions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

/**
 * Forge's patch of the inventory's effect list (EffectRenderingInventoryScreen then, EffectsInInventory now): effects not
 * visible in the inventory are left out after the spacing was chosen, and an effect's renderInventoryIcon and
 * renderInventoryText may draw its icon or its two lines of text themselves, given the row's corner as Forge gave it.
 */
@Mixin(EffectsInInventory.class)
abstract class Client27InventoryEffectsMixin {
    @Redirect(method = "renderEffects", at = @At(value = "INVOKE", target = "Lcom/google/common/collect/Ordering;sortedCopy(Ljava/lang/Iterable;)Ljava/util/List;"))
    @SuppressWarnings({"unchecked", "rawtypes"})
    private List universalcraft$visibleInInventory(Ordering ordering, Iterable effects) {
        return ClientEffects.visibleInInventory(ordering.sortedCopy(effects));
    }

    @WrapOperation(method = "renderIcons", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/ResourceLocation;IIII)V"))
    private void universalcraft$inventoryIcon(GuiGraphics graphics, RenderPipeline pipeline, ResourceLocation sprite, int x, int y, int width, int height,
                                              Operation<Void> original, @Local MobEffectInstance effect) {
        // The icon is drawn 7 pixels below the row's top; Forge gave the icon's x and the row's top.
        if (IClientMobEffectExtensions.of(effect).renderInventoryIcon(effect, (EffectsInInventory) (Object) this, graphics, x, y - 7, 0)) return;
        original.call(graphics, pipeline, sprite, x, y, width, height);
    }

    @WrapOperation(method = "renderLabels", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V", ordinal = 0))
    private void universalcraft$inventoryName(GuiGraphics graphics, Font font, Component text, int x, int y, int color, Operation<Void> original,
                                              @Local MobEffectInstance effect, @Share("text") LocalBooleanRef drawn) {
        // The name is drawn at (x + 28, top + 6); Forge gave the list's x and the row's top.
        drawn.set(IClientMobEffectExtensions.of(effect).renderInventoryText(effect, (EffectsInInventory) (Object) this, graphics, x - 28, y - 6, 0));
        if (!drawn.get()) original.call(graphics, font, text, x, y, color);
    }

    @WrapOperation(method = "renderLabels", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V", ordinal = 1))
    private void universalcraft$inventoryDuration(GuiGraphics graphics, Font font, Component text, int x, int y, int color, Operation<Void> original,
                                                  @Share("text") LocalBooleanRef drawn) {
        if (!drawn.get()) original.call(graphics, font, text, x, y, color);
    }
}
