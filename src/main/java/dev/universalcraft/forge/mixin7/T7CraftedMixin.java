package dev.universalcraft.forge.mixin7;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.ForgeEventFactory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Forge's PlayerEvent.ItemCraftedEvent, right after a crafted stack taken from the result slot hears onCraftedBy. */
@Mixin(ResultSlot.class)
abstract class T7CraftedMixin {
    @Shadow @Final private CraftingContainer craftSlots;
    @Shadow @Final private Player player;

    @Inject(method = "checkTakeAchievements", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;onCraftedBy(Lnet/minecraft/world/entity/player/Player;I)V", shift = At.Shift.AFTER))
    private void universalcraft$crafted(ItemStack stack, CallbackInfo ci) {
        ForgeEventFactory.firePlayerCraftingEvent(player, stack, craftSlots);
    }
}