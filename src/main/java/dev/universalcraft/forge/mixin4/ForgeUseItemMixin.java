package dev.universalcraft.forge.mixin4;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.universalcraft.forge.ForgeItemHooks;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Forge's using of items: the held stack may go on being used if the used item's canContinueUsing says so (in place
 * of the game's same-item test), and the stack hears onStopUsing when using stops.
 */
@Mixin(LivingEntity.class)
abstract class ForgeUseItemMixin {
    @Shadow protected ItemStack useItem;
    @Shadow protected int useItemRemaining;

    @Shadow public abstract boolean isUsingItem();

    @WrapOperation(method = "updatingUsingItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;isSameItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean universalcraft$canContinueUsing(ItemStack held, ItemStack used, Operation<Boolean> original) {
        if (!used.isEmpty() && ForgeItemHooks.overrides(used.getItem(), "canContinueUsing", ItemStack.class, ItemStack.class)) {
            return ForgeItemHooks.canContinueUsing(used, held);
        }
        return original.call(held, used);
    }

    @Inject(method = "stopUsingItem", at = @At("HEAD"))
    private void universalcraft$onStopUsing(CallbackInfo ci) {
        if (isUsingItem() && !useItem.isEmpty()) ((ForgeItemHooks.StackAccess) (Object) useItem).onStopUsing((LivingEntity) (Object) this, useItemRemaining);
    }
}