package dev.universalcraft.client27.mixin;

import com.google.common.collect.Ordering;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.universalcraft.client27.ClientEffects;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.EffectsInInventory;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.client.extensions.common.IClientMobEffectExtensions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

/**
 * The copy for 26.4, where EffectsInInventory.extractEffects draws each row's background, text and icon in one loop.
 * See the 1.21.10 copy; the row's corner is the x and y handed to extractText.
 */
@Mixin(EffectsInInventory.class)
abstract class Client27InventoryEffectsMixin {
    @Redirect(method = "extractEffects", at = @At(value = "INVOKE", target = "Lcom/google/common/collect/Ordering;sortedCopy(Ljava/lang/Iterable;)Ljava/util/List;"))
    @SuppressWarnings({"unchecked", "rawtypes"})
    private List universalcraft$visibleInInventory(Ordering ordering, Iterable effects) {
        return ClientEffects.visibleInInventory(ordering.sortedCopy(effects));
    }

    @WrapOperation(method = "extractEffects", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
    private void universalcraft$inventoryIcon(GuiGraphicsExtractor graphics, GuiPipeline pipeline, Identifier sprite, int x, int y, int width, int height,
                                              Operation<Void> original, @Local MobEffectInstance effect) {
        if (IClientMobEffectExtensions.of(effect).renderInventoryIcon(effect, (EffectsInInventory) (Object) this, graphics, x, y - 7, 0)) return;
        original.call(graphics, pipeline, sprite, x, y, width, height);
    }

    @WrapOperation(method = "extractEffects", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/EffectsInInventory;extractText(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/Component;Lnet/minecraft/client/gui/Font;IIII)V"))
    private void universalcraft$inventoryText(EffectsInInventory self, GuiGraphicsExtractor graphics, Component name, Component duration, Font font, int x, int y, int width, int spacing,
                                              Operation<Void> original, @Local MobEffectInstance effect) {
        if (IClientMobEffectExtensions.of(effect).renderInventoryText(effect, self, graphics, x, y, 0)) return;
        original.call(self, graphics, name, duration, font, x, y, width, spacing);
    }
}
