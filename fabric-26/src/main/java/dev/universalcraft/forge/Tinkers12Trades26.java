package dev.universalcraft.forge;

import dev.universalcraft.shim.T12VillagerTrades.ItemListing;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.item.trading.TradeSet;
import net.minecraft.world.item.trading.TradeSets;
import net.minecraft.world.item.trading.VillagerTrade;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.village.VillagerTradesEvent;
import net.minecraftforge.event.village.WandererTradesEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 26.4: Forge's WandererTradesEvent and VillagerTradesEvent, where trades are data (trade sets). As each server is
 * about to start (Forge: VillagerTradingManager), the events get lists that hold the trades of the matching trade
 * sets as {@link Data} listings; a list a mod changed becomes that set's pool (mixin forge.mixin12.T12TradeSetMixin):
 * the set picks from it as many offers as it would have picked from its own trades, with its own rules (duplicates
 * or not, a listing that gives no offer is dropped and another is tried), code listings asked with the trader's
 * random as in Forge. Sets no mod changed are left to the game. See tinkers12 in the report.
 */
public final class Tinkers12Trades26 implements ModInitializer {
    private static final Logger LOG = LoggerFactory.getLogger("universalcraft");
    private static final Map<ResourceKey<TradeSet>, List<ItemListing>> POOLS = new ConcurrentHashMap<>();

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTING.register(Tinkers12Trades26::post);
    }

    /** One of the game's own trades in an event's list. */
    public record Data(Holder<VillagerTrade> trade) implements ItemListing {
        @Override
        public MerchantOffer getOffer(Entity trader, RandomSource random) {
            if (!(trader.level() instanceof ServerLevel level)) return null;
            return trade.value().getOffer(new LootContext.Builder(params(level, trader)).withOptionalRandomSource(random).create(Optional.empty()));
        }
    }

    static void post(MinecraftServer server) {
        POOLS.clear();
        Registry<TradeSet> sets = server.registryAccess().lookupOrThrow(Registries.TRADE_SET);
        List<ItemListing> generic = data(sets, TradeSets.WANDERING_TRADER_COMMON), rare = data(sets, TradeSets.WANDERING_TRADER_UNCOMMON);
        List<ItemListing> generic0 = List.copyOf(generic), rare0 = List.copyOf(rare);
        MinecraftForge.EVENT_BUS.post(new WandererTradesEvent(generic, rare));
        keep(sets, TradeSets.WANDERING_TRADER_COMMON, generic0, generic);
        keep(sets, TradeSets.WANDERING_TRADER_UNCOMMON, rare0, rare);
        for (VillagerProfession profession : BuiltInRegistries.VILLAGER_PROFESSION) {
            Int2ObjectMap<List<ItemListing>> trades = new Int2ObjectOpenHashMap<>();
            Int2ObjectMap<List<ItemListing>> before = new Int2ObjectOpenHashMap<>();
            for (int level = 1; level < 6; level++) {
                ResourceKey<TradeSet> key = profession.getTrades(level);
                List<ItemListing> list = key == null ? new ArrayList<>() : data(sets, key);
                trades.put(level, list);
                before.put(level, List.copyOf(list));
            }
            MinecraftForge.EVENT_BUS.post(new VillagerTradesEvent(trades, profession));
            for (Int2ObjectMap.Entry<List<ItemListing>> e : trades.int2ObjectEntrySet()) {
                ResourceKey<TradeSet> key = profession.getTrades(e.getIntKey());
                List<ItemListing> was = before.getOrDefault(e.getIntKey(), List.of());
                if (key != null) keep(sets, key, was, e.getValue());
                else if (e.getValue() != null && !e.getValue().equals(was)) {
                    LOG.warn("Forge VillagerTradesEvent: {} has no trade set for level {}, so {} trade(s) added there are dropped",
                            BuiltInRegistries.VILLAGER_PROFESSION.getKey(profession), e.getIntKey(), e.getValue().size());
                }
            }
        }
    }

    private static List<ItemListing> data(Registry<TradeSet> sets, ResourceKey<TradeSet> key) {
        List<ItemListing> out = new ArrayList<>();
        sets.getOptional(key).ifPresent(set -> set.trades().forEach(h -> out.add(new Data(h))));
        return out;
    }

    private static void keep(Registry<TradeSet> sets, ResourceKey<TradeSet> key, List<ItemListing> before, List<ItemListing> after) {
        if (after == null || after.equals(before)) return;
        if (sets.getOptional(key).isEmpty()) {
            LOG.warn("Forge trade event: the trade set {} is missing, so {} trade(s) given for it are dropped", key.identifier(), after.size());
            return;
        }
        POOLS.put(key, new ArrayList<>(after));
    }

    /** The trader's offers from a set a mod changed, as AbstractVillager.addOffersFromTradeSet makes them; false if no mod did. */
    public static boolean addOffers(AbstractVillager trader, ServerLevel level, MerchantOffers offers, ResourceKey<TradeSet> key) {
        List<ItemListing> pool = POOLS.get(key);
        if (pool == null) return false;
        Optional<TradeSet> found = trader.registryAccess().lookupOrThrow(Registries.TRADE_SET).getOptional(key);
        if (found.isEmpty()) return false;
        TradeSet set = found.get();
        LootContext context = new LootContext.Builder(params(level, trader)).create(set.randomSequence());
        int count = set.calculateNumberOfTrades(context);
        List<ItemListing> left = new ArrayList<>(pool);
        for (int made = 0; made < count && !left.isEmpty(); ) {
            int at = context.getRandom().nextInt(left.size());
            ItemListing listing = set.allowDuplicates() ? left.get(at) : left.remove(at);
            MerchantOffer offer = listing instanceof Data d ? d.trade().value().getOffer(context) : listing.getOffer(trader, trader.getRandom());
            if (offer != null) {
                offers.add(offer);
                made++;
            } else if (set.allowDuplicates()) {
                left.remove(at);
            }
        }
        return true;
    }

    private static LootParams params(ServerLevel level, Entity trader) {
        return new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, trader.position())
                .withParameter(LootContextParams.THIS_ENTITY, trader)
                .withParameter(LootContextParams.ADDITIONAL_COST_COMPONENT_ALLOWED, Unit.INSTANCE)
                .create(LootContextParamSets.VILLAGER_TRADE);
    }
}
