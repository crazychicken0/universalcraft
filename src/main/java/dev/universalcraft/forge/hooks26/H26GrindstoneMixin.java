package dev.universalcraft.forge.hooks26;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.universalcraft.forge.H26Hooks;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Forge's grindstone treated an item that is not isRepairable as not damageable: no repair, only identical stacks merge. */
@Mixin(GrindstoneMenu.class)
abstract class H26GrindstoneMixin {
    @WrapOperation(method = "mergeItems", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;isDamageableItem()Z"))
    private boolean universalcraft$forgeRepairable(ItemStack stack, Operation<Boolean> original) {
        return original.call(stack) && H26Hooks.repairable(stack);
    }
}
