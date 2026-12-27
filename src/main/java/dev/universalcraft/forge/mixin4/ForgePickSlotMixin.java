package dev.universalcraft.forge.mixin4;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.universalcraft.forge.ForgeItemHooks;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Forge's isNotReplaceableByPickAction, in place of the game's enchanted test when picking a hotbar slot to replace.
 * The slot is found by identity: this loop only runs when no hotbar slot is empty, so every stack in it is distinct.
 */
@Mixin(Inventory.class)
abstract class ForgePickSlotMixin {
    @Shadow @Final public Player player;

    @WrapOperation(method = "getSuitableHotbarSlot", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;isEnchanted()Z"))
    private boolean universalcraft$notReplaceable(ItemStack stack, Operation<Boolean> original) {
        if (!ForgeItemHooks.overrides(stack.getItem(), "isNotReplaceableByPickAction", ItemStack.class, Player.class, int.class)) return original.call(stack);
        Inventory self = (Inventory) (Object) this;
        for (int slot = 0; slot < 9; slot++) {
            if (self.getItem(slot) == stack) return ((ForgeItemHooks.StackAccess) (Object) stack).isNotReplaceableByPickAction(player, slot);
        }
        return original.call(stack);
    }
}