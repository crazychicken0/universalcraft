package dev.universalcraft.forge.mixin5;

import dev.universalcraft.forge.ForgeRemainders;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import org.spongepowered.asm.mixin.Mixin;

/** The 26.4 copy (see main's): Fabric API's per-stack hook here is FabricItem.getCraftingRemainder(ItemStack). */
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

    /** Overrides FabricItem.getCraftingRemainder(ItemStack), which Fabric API adds to Item. */
    public ItemStackTemplate getCraftingRemainder(ItemStack stack) {
        return ForgeRemainders.template(this, stack);
    }
}
