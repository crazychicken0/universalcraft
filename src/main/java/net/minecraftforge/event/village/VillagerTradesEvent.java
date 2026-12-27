package net.minecraftforge.event.village;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraftforge.eventbus.api.Event;

import java.util.List;

/**
 * tinkers13 (1.21.10; 26.4 has its own copy): Forge's event for a villager profession's trades, posted on the Forge
 * bus once per profession as the server is about to start (dev.universalcraft.forge.T13VillagerTrades). getTrades()
 * maps the levels 1 to 5 to lists that start with the profession's trades from before the first start; what the lists
 * hold afterwards becomes the profession's trades in VillagerTrades.TRADES.
 */
public class VillagerTradesEvent extends Event {
    protected Int2ObjectMap<List<VillagerTrades.ItemListing>> trades;
    protected VillagerProfession type;

    public VillagerTradesEvent(Int2ObjectMap<List<VillagerTrades.ItemListing>> trades, VillagerProfession type) {
        this.trades = trades;
        this.type = type;
    }

    public Int2ObjectMap<List<VillagerTrades.ItemListing>> getTrades() {
        return trades;
    }

    public VillagerProfession getType() {
        return type;
    }
}
