package dev.universalcraft.forge.mixin8;

import dev.universalcraft.forge.ForgeFuel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.BlastFurnaceMenu;
import net.minecraft.world.inventory.SmokerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forge's furnace screens move a stack to the fuel slot when ForgeHooks.getBurnTime gives it a burn time (ForgeFuel).
 * 26.4's menus no longer keep their recipe type; it is the game's own kind of menu (other mods' menus count as
 * furnaces). On a client of a remote server, a stack with a cooking fuel component counts too, as in the game.
 */
@Mixin(AbstractFurnaceMenu.class)
abstract class T8FurnaceMenuMixin {
    @Inject(method = "isFuel", at = @At("HEAD"), cancellable = true)
    private void universalcraft$isFuel(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        Object menu = this;
        RecipeType<?> type = menu instanceof BlastFurnaceMenu ? RecipeType.BLASTING
                : menu instanceof SmokerMenu ? RecipeType.SMOKING : RecipeType.SMELTING;
        boolean remote = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer() == null; // a client on a server: no fuel values to work out
        cir.setReturnValue(ForgeFuel.burnTime(stack, type) > 0 || remote && stack.has(DataComponents.COOKING_FUEL));
    }
}
