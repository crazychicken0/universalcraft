package dev.universalcraft.screens33.hooks;

import dev.universalcraft.shim.C27Props;
import net.minecraft.world.food.FoodProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** screens33: what a mod's builder marked as meat() built. */
@Mixin(FoodProperties.Builder.class)
abstract class S33FoodBuilderMixin {
    @Inject(method = "build", at = @At("RETURN"))
    private void universalcraft$meat(CallbackInfoReturnable<FoodProperties> info) {
        C27Props.built((FoodProperties.Builder) (Object) this, info.getReturnValue());
    }
}