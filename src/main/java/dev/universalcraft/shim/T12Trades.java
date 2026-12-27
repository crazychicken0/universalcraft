package dev.universalcraft.shim;

import net.minecraft.core.component.DataComponentExactPredicate;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.PatchedDataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;

/** tinkers12: merchant offers made the 1.20.1 way (new rule in tinkers12.rules). */
public final class T12Trades {
    private T12Trades() { }

    /**
     * new MerchantOffer(ItemStack cost, ItemStack result, maxUses, xp, priceMultiplier) of 1.20.1, which costs are
     * ItemCosts now: the cost's item and count, and the data it carried beyond its item's defaults (the old trade
     * wanted the offered stack's tag to hold the cost's tag; now its components must hold the cost's).
     */
    public static MerchantOffer offer(ItemStack cost, ItemStack result, int maxUses, int xp, float priceMultiplier) {
        return new MerchantOffer(cost(cost), result, maxUses, xp, priceMultiplier);
    }

    static ItemCost cost(ItemStack stack) {
        DataComponentPatch patch = stack.getComponentsPatch();
        if (patch.isEmpty()) return new ItemCost(stack.getItem(), stack.getCount());
        DataComponentMap added = PatchedDataComponentMap.fromPatch(DataComponentMap.EMPTY, patch);
        return new ItemCost(BuiltInRegistries.ITEM.wrapAsHolder(stack.getItem()), stack.getCount(), DataComponentExactPredicate.allOf(added));
    }
}
