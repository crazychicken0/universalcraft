package dev.universalcraft.forge.mixin8;

import dev.universalcraft.forge.ForgeFuel;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Forge's furnace screens move a stack to the fuel slot when ForgeHooks.getBurnTime gives it a burn time (ForgeFuel). 1.21.10. */
@Mixin(AbstractFurnaceMenu.class)
abstract class T8FurnaceMenuMixin {
    @Shadow @Final protected Level level;
    @Shadow @Final private RecipeType<? extends AbstractCookingRecipe> recipeType;

    @Inject(method = "isFuel", at = @At("HEAD"), cancellable = true)
    private void universalcraft$isFuel(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(ForgeFuel.burnTime(stack, recipeType, level.fuelValues().burnDuration(stack)) > 0);
    }
}
