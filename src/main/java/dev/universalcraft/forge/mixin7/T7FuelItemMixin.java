package dev.universalcraft.forge.mixin7;

import dev.universalcraft.forge.ForgeFuel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

/** Forge's Item.getBurnTime(stack, recipeType), default -1 ("ask the game"); ForgeHooks.getBurnTime calls it. */
@Mixin(Item.class)
abstract class T7FuelItemMixin implements ForgeFuel.Burnable {
    @Override
    public int getBurnTime(ItemStack stack, @Nullable RecipeType<?> recipeType) {
        return -1;
    }
}