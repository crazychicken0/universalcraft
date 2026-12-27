package dev.universalcraft.forge.mixin11;

import net.minecraft.world.entity.npc.VillagerTrades;
import org.apache.commons.lang3.tuple.Pair;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

/** 1.21.10 only: the wandering trader's pools are an immutable list; Forge's WandererTradesEvent replaces them (Tinkers11Trades). */
@Mixin(VillagerTrades.class)
public interface T11VillagerTradesAccess {
    @Mutable
    @Accessor("WANDERING_TRADER_TRADES")
    static void universalcraft$setWanderingTrades(List<Pair<VillagerTrades.ItemListing[], Integer>> pools) {
        throw new AssertionError();
    }
}
