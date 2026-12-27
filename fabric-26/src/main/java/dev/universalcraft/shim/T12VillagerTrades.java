package dev.universalcraft.shim;

import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.trading.MerchantOffer;

/**
 * Stands in on 26.4 for the old VillagerTrades (class rules in tinkers12-26.rules), where trades became data (trade
 * sets of VillagerTrade). Only its ItemListing is here: a trade made in code. Forge's WandererTradesEvent and
 * VillagerTradesEvent hand mods lists of them, which then become the pools of the matching trade sets
 * (dev.universalcraft.forge.Tinkers12Trades26). The game's own trades sit in those lists as Tinkers12Trades26.Data listings.
 */
public final class T12VillagerTrades {
    private T12VillagerTrades() { }

    /** VillagerTrades.ItemListing: makes an offer for the trader, or null for none. */
    public interface ItemListing {
        MerchantOffer getOffer(Entity trader, RandomSource random);
    }
}
