package net.minecraftforge.event.village;

import dev.universalcraft.shim.T12VillagerTrades;
import net.minecraftforge.eventbus.api.Event;

import java.util.List;

/**
 * 26.4 copy of Forge's event for the wandering trader's trade pools, posted on the Forge bus as the server is about
 * to start (dev.universalcraft.forge.Tinkers12Trades26). The lists start with the trades of the game's trade sets
 * wandering_trader/common (generic) and wandering_trader/uncommon (rare); what they hold afterwards is what those
 * sets pick from, as many as before. The buying set, which Forge 1.20.1 did not have, is left as it is.
 */
public class WandererTradesEvent extends Event {
    private final List<T12VillagerTrades.ItemListing> generic;
    private final List<T12VillagerTrades.ItemListing> rare;

    public WandererTradesEvent(List<T12VillagerTrades.ItemListing> generic, List<T12VillagerTrades.ItemListing> rare) {
        this.generic = generic;
        this.rare = rare;
    }

    public List<T12VillagerTrades.ItemListing> getGenericTrades() {
        return generic;
    }

    public List<T12VillagerTrades.ItemListing> getRareTrades() {
        return rare;
    }
}
