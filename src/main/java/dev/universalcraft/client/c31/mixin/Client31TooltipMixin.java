package dev.universalcraft.client.c31.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

/**
 * Posts Forge's ItemTooltipEvent with the lines ItemStack.getTooltipLines made, before it returns them, where Forge's
 * ForgeEventFactory.onItemTooltip posted it. A tooltip the stack hides (TooltipDisplay.hideTooltip, outside creative
 * mode, since 1.21.5) is an empty unmodifiable list that is never shown, and no event is posted for it.
 */
@Mixin(ItemStack.class)
abstract class Client31TooltipMixin {
    @Inject(method = "getTooltipLines", at = @At("RETURN"))
    private void universalcraft$tooltipEvent(Item.TooltipContext context, Player player, TooltipFlag flag, CallbackInfoReturnable<List<Component>> cir) {
        List<Component> lines = cir.getReturnValue();
        if (!(lines instanceof ArrayList)) return;
        MinecraftForge.EVENT_BUS.post(new ItemTooltipEvent((ItemStack) (Object) this, player, lines, flag));
    }
}
