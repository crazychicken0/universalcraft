package net.minecraftforge.event.village;

import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraftforge.eventbus.api.Event;

import java.util.List;

/**
 * Forge's event for the wandering trader's trade pools, posted on the Forge bus as the server is about to start with
 * fresh copies of the pools (generic = pool 1, rare = pool 2); what the lists hold afterwards becomes the pools
 * (dev.universalcraft.forge.Tinkers11Trades). 1.21.10 only: 26.4 turned trades into data (trade sets) and has no
 * ItemListing, so on 26.4 this class is left out and mods using it stay blocked.
 */
public class WandererTradesEvent extends Event {
    private final List<VillagerTrades.ItemListing> generic;
    private final List<VillagerTrades.ItemListing> rare;

    public WandererTradesEvent(List<VillagerTrades.ItemListing> generic, List<VillagerTrades.ItemListing> rare) {
        this.generic = generic;
        this.rare = rare;
    }

    public List<VillagerTrades.ItemListing> getGenericTrades() {
        return generic;
    }

    public List<VillagerTrades.ItemListing> getRareTrades() {
        return rare;
    }
}
