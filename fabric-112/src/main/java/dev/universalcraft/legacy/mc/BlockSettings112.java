package dev.universalcraft.legacy.mc;

/**
 * Stands in for AbstractBlock.Settings (1.16+). 1.12.2 blocks take a Material and then setters; what is set here
 * is applied by {@link Block112}. Only the settings with a 1.12.2 meaning are offered; a mod that uses another one
 * is refused by the converter, because the method is missing here.
 */
public final class BlockSettings112 {
    Key112 key;
    float hardness;
    float resistance;
    boolean requiresTool;
    int luminance;
    boolean randomTicks;
    float slipperiness = 0.6F;

    public static BlockSettings112 create() {
        return new BlockSettings112();
    }

    public BlockSettings112 registryKey(Key112 key) {
        this.key = key;
        return this;
    }

    public BlockSettings112 strength(float strength) {
        return strength(strength, strength);
    }

    public BlockSettings112 strength(float hardness, float resistance) {
        this.hardness = hardness;
        this.resistance = resistance;
        return this;
    }

    public BlockSettings112 hardness(float hardness) {
        this.hardness = hardness;
        return this;
    }

    public BlockSettings112 resistance(float resistance) {
        this.resistance = resistance;
        return this;
    }

    public BlockSettings112 requiresTool() {
        this.requiresTool = true;
        return this;
    }

    public BlockSettings112 breakInstantly() {
        return strength(0.0F);
    }

    public BlockSettings112 ticksRandomly() {
        this.randomTicks = true;
        return this;
    }

    public BlockSettings112 slipperiness(float slipperiness) {
        this.slipperiness = slipperiness;
        return this;
    }
}