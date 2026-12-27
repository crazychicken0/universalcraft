package dev.universalcraft.forge.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.universalcraft.forge.ForgeTools;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.TripWireBlock;
import net.minecraftforge.common.ToolActions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Forge asks canPerformAction(SHEARS_DISARM) where vanilla asks for shears when tripwire is broken. */
@Mixin(TripWireBlock.class)
abstract class ForgeShearsWireMixin {
    @WrapOperation(method = "playerWillDestroy", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private boolean universalcraft$shears(ItemStack stack, Item item, Operation<Boolean> original) {
        boolean vanilla = original.call(stack, item);
        return item == Items.SHEARS ? ForgeTools.orCan(vanilla, stack, ToolActions.SHEARS_DISARM) : vanilla;
    }
}