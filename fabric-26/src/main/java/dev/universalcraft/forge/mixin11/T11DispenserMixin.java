package dev.universalcraft.forge.mixin11;

import dev.universalcraft.shim.T11Dispense26;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** 26.4: a behaviour bound in code (old DispenserBlock.registerBehavior, T11Dispense26) comes before the item's data. */
@Mixin(DispenserBlock.class)
abstract class T11DispenserMixin {
    @Inject(method = "getDispenseMethods", at = @At("HEAD"), cancellable = true)
    private void universalcraft$codeBehavior(ServerLevel level, ItemStack stack, CallbackInfoReturnable<List<DispenseBehavior>> cir) {
        List<DispenseBehavior> code = T11Dispense26.behaviors(stack.getItem());
        if (code != null && stack.isItemEnabled(level.enabledFeatures())) cir.setReturnValue(code);
    }
}
