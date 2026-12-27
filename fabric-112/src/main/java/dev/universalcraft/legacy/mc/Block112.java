package dev.universalcraft.legacy.mc;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.material.MaterialColor;

/**
 * A 1.12.2 block built from modern settings. Each block gets its own solid, opaque Material, so that, as with modern
 * default settings, no tool is needed unless requiresTool() was set.
 */
public class Block112 extends Block {
    public Block112(BlockSettings112 s) {
        super(material(s));
        setStrength(s.hardness);
        // Modern resistance R is what 1.12.2 calls blastResistance / 5, and setResistance(r) stores r * 3.
        setResistance(s.resistance * 5.0F / 3.0F);
        setTickRandomly(s.randomTicks);
        if (s.luminance > 0) setLightLevel(s.luminance / 15.0F);
        slipperiness = s.slipperiness;
    }

    private static Material material(BlockSettings112 s) {
        // requiresTool() is protected in 1.12.2, so it is called from a subclass.
        return s.requiresTool ? new Material(MaterialColor.STONE) { { requiresTool(); } } : new Material(MaterialColor.STONE);
    }
}