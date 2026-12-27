package dev.universalcraft.forge.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.universalcraft.forge.ForgeTools;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraftforge.common.ToolAction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Forge's ItemStack.canPerformAction, and Forge's axe, shovel and hoe use on blocks that override
 * getToolModifiedState, in place of the item's own use (the stack's checks and statistics around it stay).
 */
@Mixin(ItemStack.class)
abstract class ForgeToolStackMixin implements ForgeTools.StackAccess {
    @Override
    public boolean canPerformAction(ToolAction toolAction) {
        ItemStack self = (ItemStack) (Object) this;
        return ((ForgeTools.ItemAccess) self.getItem()).canPerformAction(self, toolAction);
    }

    @WrapOperation(method = "useOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/Item;useOn(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;"))
    private InteractionResult universalcraft$forgeToolUse(Item item, UseOnContext context, Operation<InteractionResult> original) {
        InteractionResult forge = ForgeTools.useOn(item, context);
        return forge != null ? forge : original.call(item, context);
    }
}