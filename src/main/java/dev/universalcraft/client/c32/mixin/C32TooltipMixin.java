package dev.universalcraft.client.c32.mixin;

import dev.universalcraft.client.c32.C32ClientHooks;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.function.Consumer;

/** Forge's item default hide flags (getDefaultTooltipHideFlags) and LinkageError guard around appendHoverText. */
@Mixin(ItemStack.class)
abstract class C32TooltipMixin {
    @ModifyVariable(method = "addDetailsToTooltip", at = @At("HEAD"), argsOnly = true)
    private TooltipDisplay universalcraft$defaultHideFlags(TooltipDisplay display) {
        return C32ClientHooks.tooltipDisplay((ItemStack) (Object) this, display);
    }

    @Redirect(method = "addDetailsToTooltip",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/Item;appendHoverText(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/Item$TooltipContext;Lnet/minecraft/world/item/component/TooltipDisplay;Ljava/util/function/Consumer;Lnet/minecraft/world/item/TooltipFlag;)V"))
    private void universalcraft$safeAppendHoverText(Item item, ItemStack stack, Item.TooltipContext context,
            TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        try {
            item.appendHoverText(stack, context, display, tooltip, flag);
        } catch (LinkageError e) {
            C32ClientHooks.tooltipFailed(item, e);
        }
    }
}
