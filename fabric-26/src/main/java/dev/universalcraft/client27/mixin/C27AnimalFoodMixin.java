package dev.universalcraft.client27.mixin;

import dev.universalcraft.shim.C27Animals;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Food that mods added to the chicken's, the pig's and the cat's lists (see C27Animals). */
@Mixin({Chicken.class, Pig.class, Cat.class})
abstract class C27AnimalFoodMixin {
    @Inject(method = "isFood", at = @At("RETURN"), cancellable = true)
    private void universalcraft$modFood(ItemStack stack, CallbackInfoReturnable<Boolean> info) {
        if (info.getReturnValueZ()) return;
        Object self = this;
        boolean added = self instanceof Chicken ? C27Animals.addedChickenFood(stack)
                : self instanceof Pig ? C27Animals.addedPigFood(stack) : C27Animals.addedCatFood(stack);
        if (added) info.setReturnValue(true);
    }
}