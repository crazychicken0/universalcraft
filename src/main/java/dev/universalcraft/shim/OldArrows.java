package dev.universalcraft.shim;

import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;

/**
 * ThrownTrident.tridentItem, gone since 1.20.5: the thrown stack is now the arrow's pickup stack, which getPickupItem
 * copies as tridentItem was. One difference: setting an empty stack gives the arrow its default item instead.
 */
public final class OldArrows {
    private OldArrows() { }

    /** Implemented by AbstractArrow through a mixin: its protected setter. */
    public interface PickupAccess {
        void universalcraft$setPickupItemStack(ItemStack stack);
    }

    public static ItemStack tridentItem(ThrownTrident trident) {
        return trident.getPickupItemStackOrigin();
    }

    public static void setTridentItem(ThrownTrident trident, ItemStack stack) {
        ((PickupAccess) trident).universalcraft$setPickupItemStack(stack);
    }
}