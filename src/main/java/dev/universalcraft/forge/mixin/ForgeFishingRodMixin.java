package dev.universalcraft.forge.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.universalcraft.forge.ForgeTools;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.ToolActions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Forge keeps a hook out while the player holds anything that can perform FISHING_ROD_CAST, not only a fishing rod. */
@Mixin(FishingHook.class)
abstract class ForgeFishingRodMixin {
    @WrapOperation(method = "shouldStopFishing", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private boolean universalcraft$rod(ItemStack stack, Item item, Operation<Boolean> original) {
        boolean vanilla = original.call(stack, item);
        return item == Items.FISHING_ROD ? ForgeTools.orCan(vanilla, stack, ToolActions.FISHING_ROD_CAST) : vanilla;
    }
}