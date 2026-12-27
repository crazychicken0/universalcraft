package dev.universalcraft.forge;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.village.WandererTradesEvent;
import org.apache.commons.lang3.tuple.Pair;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Forge's WandererTradesEvent (VillagerTradingManager): as each server is about to start, the wandering trader's
 * generic and rare pools are copied from what they held before the first start, the event is posted, and the lists
 * become the pools (their pick counts unchanged). The buying pool, which Forge 1.20.1 did not have, is left as it is.
 * 1.21.10 only (listed in its fabric.mod.json alone).
 */
public final class Tinkers11Trades implements ModInitializer {
    /** The game's pools: 0 buying, 1 the rare ("special") items, 2 the common ones (as Fabric API's TradeOfferHelper). */
    private static final int RARE = 1, GENERIC = 2;
    private static VillagerTrades.ItemListing[] generic0, rare0;

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> post());
    }

    static void post() {
        List<Pair<VillagerTrades.ItemListing[], Integer>> pools = new ArrayList<>(VillagerTrades.WANDERING_TRADER_TRADES);
        if (generic0 == null) {
            generic0 = pools.get(GENERIC).getLeft();
            rare0 = pools.get(RARE).getLeft();
        }
        List<VillagerTrades.ItemListing> generic = new ArrayList<>(Arrays.asList(generic0)), rare = new ArrayList<>(Arrays.asList(rare0));
        MinecraftForge.EVENT_BUS.post(new WandererTradesEvent(generic, rare));
        pools.set(GENERIC, Pair.of(generic.toArray(VillagerTrades.ItemListing[]::new), pools.get(GENERIC).getRight()));
        pools.set(RARE, Pair.of(rare.toArray(VillagerTrades.ItemListing[]::new), pools.get(RARE).getRight()));
        dev.universalcraft.forge.mixin11.T11VillagerTradesAccess.universalcraft$setWanderingTrades(pools);
    }
}
