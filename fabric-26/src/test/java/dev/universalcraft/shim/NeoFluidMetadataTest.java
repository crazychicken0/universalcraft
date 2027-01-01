package dev.universalcraft.shim;

import net.minecraft.world.item.Rarity;
import net.minecraftforge.fluids.FluidType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class NeoFluidMetadataTest {
    @Test
    void copiedPropertiesRetainLightDescriptionAndPhysicalMetadata() {
        var source = new FluidType(FluidType.Properties.create().descriptionId("fluid.test.molten")
                .lightLevel(12).density(1950).temperature(1234).viscosity(4300).rarity(Rarity.RARE));
        // The bundled Forge builder has the same property signatures as NeoForge's optional external class.
        var copy = (FluidType) NeoFluidTypes.adapt(FluidType.class, source);
        assertNotSame(source, copy);
        assertEquals(source.getDescriptionId(), copy.getDescriptionId());
        assertEquals(source.getLightLevel(), copy.getLightLevel());
        assertEquals(source.getDensity(), copy.getDensity());
        assertEquals(source.getTemperature(), copy.getTemperature());
        assertEquals(source.getViscosity(), copy.getViscosity());
        assertEquals(source.getRarity(), copy.getRarity());
    }
}
