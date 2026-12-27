package dev.universalcraft.forge.mixin8;

import dev.universalcraft.forge.ForgeFuel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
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
 * FurnaceFuelBurnTimeEvent (ForgeFuel). On 26.4 the game's fuel is the stack's cooking fuel component, worked out
 * with the furnace's own loot context, and the fuel slot takes stacks that have one.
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
    private void universalcraft$burnTime(ServerLevel level, ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(ForgeFuel.burnTime(stack, universalcraft$recipeType, cir.getReturnValueI()));
    }

    /** The fuel slot: the game takes a stack with a cooking fuel component; Forge, one that has a burn time. */
    @Redirect(method = "canPlaceItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;has(Lnet/minecraft/core/component/DataComponentType;)Z"))
    private boolean universalcraft$isFuel(ItemStack stack, DataComponentType<?> component) {
        return ForgeFuel.burnTime(stack, universalcraft$recipeType) > 0;
    }
}
