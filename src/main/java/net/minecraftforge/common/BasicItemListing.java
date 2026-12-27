package net.minecraftforge.common;

import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;

import java.util.Optional;

/** Forge: a villager trade with fixed stacks. */
public class BasicItemListing implements VillagerTrades.ItemListing {
    protected final ItemStack price;
    protected final ItemStack price2;
    protected final ItemStack forSale;
    protected final int maxTrades;
    protected final int xp;
    protected final float priceMult;

    public BasicItemListing(ItemStack price, ItemStack price2, ItemStack forSale, int maxTrades, int xp, float priceMult) {
        this.price = price;
        this.price2 = price2;
        this.forSale = forSale;
        this.maxTrades = maxTrades;
        this.xp = xp;
        this.priceMult = priceMult;
    }

    public BasicItemListing(ItemStack price, ItemStack forSale, int maxTrades, int xp, float priceMult) {
        this(price, ItemStack.EMPTY, forSale, maxTrades, xp, priceMult);
    }

    public BasicItemListing(int emeralds, ItemStack forSale, int maxTrades, int xp, float mult) {
        this(new ItemStack(net.minecraft.world.item.Items.EMERALD, emeralds), forSale, maxTrades, xp, mult);
    }

    @Override
    public MerchantOffer getOffer(Entity trader, RandomSource random) {
        Optional<ItemCost> second = price2.isEmpty() ? Optional.empty() : Optional.of(new ItemCost(price2.getItem(), price2.getCount()));
        return new MerchantOffer(new ItemCost(price.getItem(), price.getCount()), second, forSale.copy(), maxTrades, xp, priceMult);
    }
}