package dev.universalcraft.forge.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.universalcraft.forge.ForgeTools;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.PumpkinBlock;
import net.minecraftforge.common.ToolActions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Forge asks canPerformAction where vanilla asks for shears: harvesting a hive, carving a pumpkin. */
@Mixin({BeehiveBlock.class, PumpkinBlock.class})
abstract class ForgeShearsUseMixin {
    @WrapOperation(method = "useItemOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private boolean universalcraft$shears(ItemStack stack, Item item, Operation<Boolean> original) {
        boolean vanilla = original.call(stack, item);
        if (item != Items.SHEARS) return vanilla;
        return ForgeTools.orCan(vanilla, stack, (Object) this instanceof BeehiveBlock ? ToolActions.SHEARS_HARVEST : ToolActions.SHEARS_CARVE);
    }
}