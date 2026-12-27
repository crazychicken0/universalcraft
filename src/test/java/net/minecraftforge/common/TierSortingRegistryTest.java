package net.minecraftforge.common;

import dev.universalcraft.shim.OldTiers;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class TierSortingRegistryTest {
    @BeforeAll
    static void startGame() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void vanillaTiersSortAsForgeSortsThem() {
        assertEquals(List.of(OldTiers.WOOD, OldTiers.GOLD, OldTiers.STONE, OldTiers.IRON, OldTiers.DIAMOND, OldTiers.NETHERITE),
                TierSortingRegistry.sorted());
    }

    @Test
    void vanillaTiersHaveForgesNames() {
        assertSame(OldTiers.NETHERITE, TierSortingRegistry.byName(net.minecraft.resources.ResourceLocation.withDefaultNamespace("netherite")));
        assertEquals("minecraft:gold", TierSortingRegistry.getName(OldTiers.GOLD).toString());
    }
}