package dev.universalcraft.forge;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.village.VillagerTradesEvent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * tinkers13: Forge's VillagerTradesEvent on 1.21.10 (VillagerTradingManager.postVillagerEvents). As each server is
 * about to start, for every profession in the registry: lists for levels 1 to 5 are filled from the profession's
 * trades as they were before the first start (Forge's VANILLA_TRADES copy), the event is posted, and the lists become
 * the profession's entry in VillagerTrades.TRADES. The trade rebalance experiment's EXPERIMENTAL_TRADES, which Forge
 * 1.20.1 did not have, are left as they are. 1.21.10 only (listed in its fabric.mod.json alone); 26.4 has
 * Tinkers12Trades26.
 */
public final class T13VillagerTrades implements ModInitializer {
    private static Map<ResourceKey<VillagerProfession>, Int2ObjectMap<VillagerTrades.ItemListing[]>> original;

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> post());
    }

    static synchronized void post() {
        if (original == null) original = new HashMap<>(VillagerTrades.TRADES);
        for (Holder.Reference<VillagerProfession> profession : BuiltInRegistries.VILLAGER_PROFESSION.listElements().toList()) {
            Int2ObjectMap<VillagerTrades.ItemListing[]> before = original.getOrDefault(profession.key(), new Int2ObjectOpenHashMap<>());
            Int2ObjectMap<List<VillagerTrades.ItemListing>> lists = new Int2ObjectOpenHashMap<>();
            for (int level = 1; level < 6; level++) lists.put(level, new ArrayList<>());
            before.int2ObjectEntrySet().forEach(e -> lists.computeIfAbsent(e.getIntKey(), k -> new ArrayList<>()).addAll(Arrays.asList(e.getValue())));
            MinecraftForge.EVENT_BUS.post(new VillagerTradesEvent(lists, profession.value()));
            Int2ObjectMap<VillagerTrades.ItemListing[]> after = new Int2ObjectOpenHashMap<>();
            lists.int2ObjectEntrySet().forEach(e -> after.put(e.getIntKey(), e.getValue().toArray(VillagerTrades.ItemListing[]::new)));
            VillagerTrades.TRADES.put(profession.key(), after);
        }
    }
}
