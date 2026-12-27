package dev.universalcraft.forge.mixin5;

import dev.universalcraft.forge.ForgeRemainders;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Forge's Item.getCraftingRemainingItem(ItemStack) and hasCraftingRemainingItem(ItemStack), with Forge's defaults;
 * converted mods' items override them. Fabric API's per-stack hook (FabricItem.getRecipeRemainder, which the game's
 * recipes, furnaces and brewing stand call through Fabric's mixins) is answered from them. Without Fabric API the
 * game does not ask, as before.
 */
@Mixin(Item.class)
abstract class ForgeRemainderItemMixin implements ForgeRemainders.ItemAccess {
    @Override
    public ItemStack getCraftingRemainingItem(ItemStack stack) {
        return hasCraftingRemainingItem(stack) ? ForgeRemainders.vanilla((Item) (Object) this) : ItemStack.EMPTY;
    }

    @Override
    public boolean hasCraftingRemainingItem(ItemStack stack) {
        return ForgeRemainders.vanillaHas((Item) (Object) this);
    }

    /** Overrides FabricItem.getRecipeRemainder, which Fabric API adds to Item. */
    public ItemStack getRecipeRemainder(ItemStack stack) {
        return ForgeRemainders.forFabric(this, stack);
    }
}
