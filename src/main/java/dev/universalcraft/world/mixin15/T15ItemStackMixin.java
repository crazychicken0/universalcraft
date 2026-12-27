package dev.universalcraft.world.mixin15;

import dev.universalcraft.world.T15ItemHooks;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * tinkers15: 1.20.1's ItemStack.getRarity asked the item (Item.getRarity(ItemStack)); an old item that overrides it
 * (see T15ItemMixin) is asked here. Other items keep the game's answer.
 */
@Mixin(ItemStack.class)
abstract class T15ItemStackMixin {
    @Shadow
    public abstract Item getItem();

    @Inject(method = "getRarity", at = @At("HEAD"), cancellable = true)
    private void universalcraft$oldRarity(CallbackInfoReturnable<Rarity> cir) {
        Item item = getItem();
        if (T15ItemHooks.overrides(item.getClass(), "universalcraft$getRarity", Item.class, ItemStack.class)) {
            cir.setReturnValue(((T15ItemHooks.Rarities) item).universalcraft$getRarity((ItemStack) (Object) this));
        }
    }
}
