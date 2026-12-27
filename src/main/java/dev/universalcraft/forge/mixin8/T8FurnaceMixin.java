package dev.universalcraft.forge.mixin8;

import dev.universalcraft.forge.ForgeFuel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.FuelValues;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forge's furnaces (and blast furnaces and smokers) ask ForgeHooks.getBurnTime(stack, recipeType) how long a fuel
 * burns and whether a stack goes in the fuel slot: the item's own Forge getBurnTime first, then the game's fuel, then
 * FurnaceFuelBurnTimeEvent (ForgeFuel). On 1.21.10 (a 26.4 copy has the same name).
 */
@Mixin(AbstractFurnaceBlockEntity.class)
abstract class T8FurnaceMixin {
    @Unique private RecipeType<?> universalcraft$recipeType;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void universalcraft$type(BlockEntityType<?> type, BlockPos pos, BlockState state,
                                     RecipeType<? extends AbstractCookingRecipe> recipeType, CallbackInfo ci) {
        universalcraft$recipeType = recipeType;
    }

    @Inject(method = "getBurnDuration", at = @At("RETURN"), cancellable = true)
    private void universalcraft$burnTime(FuelValues fuel, ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(ForgeFuel.burnTime(stack, universalcraft$recipeType, cir.getReturnValueI()));
    }

    @Redirect(method = "canPlaceItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/entity/FuelValues;isFuel(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean universalcraft$isFuel(FuelValues fuel, ItemStack stack) {
        return ForgeFuel.burnTime(stack, universalcraft$recipeType, fuel.burnDuration(stack)) > 0;
    }
}
