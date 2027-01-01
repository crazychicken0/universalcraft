package dev.universalcraft.shim;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Item;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class LegacyEggColorsTest {
    @Test
    void colorsAreTakenOnlyByTheEggReceivingTheOriginalProperties() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        var properties = new Item.Properties();
        assertSame(properties, W26World.coloredSpawnEggProperties(null, 0x114477, 0x336699, properties));
        assertNull(LegacyEggColors.take(new Item.Properties()));
        assertEquals(new LegacyEggColors(0x114477, 0x336699), LegacyEggColors.take(properties));
        assertNull(LegacyEggColors.take(properties));
    }
}
