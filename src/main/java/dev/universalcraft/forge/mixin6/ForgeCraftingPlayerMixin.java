package dev.universalcraft.forge.mixin6;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Forge's crafting player: as in Forge, ResultSlot.onTake sets it while the recipe's remaining items are worked out,
 * and clears it after.
 */
@Mixin(ResultSlot.class)
abstract class ForgeCraftingPlayerMixin {
    @WrapOperation(method = "onTake", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/ResultSlot;getRemainingItems(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/world/level/Level;)Lnet/minecraft/core/NonNullList;"))
    private NonNullList<ItemStack> universalcraft$craftingPlayer(ResultSlot slot, CraftingInput input, Level level, Operation<NonNullList<ItemStack>> original,
                                                                 @Local(argsOnly = true) Player player) {
        ForgeHooks.setCraftingPlayer(player);
        try {
            return original.call(slot, input, level);
        } finally {
            ForgeHooks.setCraftingPlayer(null);
        }
    }
}
