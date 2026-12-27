package net.minecraftforge.event.village;

import dev.universalcraft.shim.T12VillagerTrades;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraftforge.eventbus.api.Event;

import java.util.List;

/**
 * 26.4: Forge's event for a villager profession's trades, posted on the Forge bus once per profession as the server is
 * about to start (dev.universalcraft.forge.Tinkers12Trades26). getTrades() maps the levels 1 to 5 to lists that start
 * with the trades of the profession's trade set for that level; what a list holds afterwards is what that set picks
 * from. A level the profession has no trade set for has nowhere to go: listings added there are dropped, with a warning.
 */
public class VillagerTradesEvent extends Event {
    protected Int2ObjectMap<List<T12VillagerTrades.ItemListing>> trades;
    protected VillagerProfession type;

    public VillagerTradesEvent(Int2ObjectMap<List<T12VillagerTrades.ItemListing>> trades, VillagerProfession type) {
        this.trades = trades;
        this.type = type;
    }

    public Int2ObjectMap<List<T12VillagerTrades.ItemListing>> getTrades() {
        return trades;
    }

    public VillagerProfession getType() {
        return type;
    }
}
