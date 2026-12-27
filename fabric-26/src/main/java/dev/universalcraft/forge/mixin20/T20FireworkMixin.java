package dev.universalcraft.forge.mixin20;

import dev.universalcraft.shim.T20Shims26;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.crafting.FireworkStarRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

/** A star shape a mod added: asked when the recipe's own data names no shape for the item. */
@Mixin(FireworkStarRecipe.class)
public class T20FireworkMixin {
    @Inject(method = "findShape", at = @At("RETURN"), cancellable = true)
    private void universalcraft$modShapes(ItemStack stack, CallbackInfoReturnable<FireworkExplosion.Shape> cir) {
        if (cir.getReturnValue() != null || stack.isEmpty()) return;
        Map<Item, FireworkExplosion.Shape> shapes = T20Shims26.fireworkShapes();
        FireworkExplosion.Shape shape = shapes.get(stack.getItem());
        if (shape != null) cir.setReturnValue(shape);
    }
}
