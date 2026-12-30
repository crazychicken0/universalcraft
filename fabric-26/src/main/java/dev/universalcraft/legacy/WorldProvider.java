package dev.universalcraft.legacy;

import net.minecraft.world.level.Level;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Minecraft 1.12.2 WorldProvider answered from a 26.4 Level.
 * Standard dimensions keep their 1.12.2 IDs (overworld 0, nether -1, end 1); any other dimension receives a stable ID >= 2.
 */
public class WorldProvider {
    private static final Map<String, Integer> DIMENSION_IDS = new ConcurrentHashMap<>();
    private static final AtomicInteger NEXT_ID = new AtomicInteger(2);
    private static final Map<Level, WorldProvider> BY_LEVEL = Collections.synchronizedMap(new WeakHashMap<>());

    private final Level level;
    private int dimensionId;

    WorldProvider(Level level) {
        this.level = level;
        this.dimensionId = dimensionId(level.dimension().identifier().toString());
    }

    public static WorldProvider of(Level level) {
        if (level == null) return null;
        return BY_LEVEL.computeIfAbsent(level, WorldProvider::new);
    }

    public static int dimensionId(String key) {
        if ("minecraft:overworld".equals(key)) return 0;
        if ("minecraft:the_nether".equals(key)) return -1;
        if ("minecraft:the_end".equals(key)) return 1;
        return DIMENSION_IDS.computeIfAbsent(key, k -> NEXT_ID.getAndIncrement());
    }

    public int getDimension() {
        return dimensionId;
    }

    public void setDimension(int dim) {
        this.dimensionId = dim;
    }

    public DimensionType func_186058_p() {
        if (level.dimension() == Level.NETHER) return DimensionType.NETHER;
        if (level.dimension() == Level.END) return DimensionType.THE_END;
        return DimensionType.OVERWORLD;
    }

    public boolean isNether() {
        return level.dimension() == Level.NETHER;
    }

    public boolean func_177500_n() {
        return isNether();
    }

    public boolean func_76569_d() {
        return level.dimension() == Level.OVERWORLD;
    }

    public boolean func_191066_m() {
        return level.dimensionType().hasSkyLight();
    }

    public boolean func_177495_o() {
        return !level.dimensionType().hasSkyLight();
    }

    public boolean func_76567_e() {
        return level.dimension() == Level.OVERWORLD;
    }

    public boolean isDaytime() {
        return level.isBrightOutside();
    }

    public long getWorldTime() {
        return level.getOverworldClockTime();
    }

    public double getMovementFactor() {
        return level.dimensionType().coordinateScale();
    }

    public float func_76571_f() {
        return 192.0F;
    }

    public boolean isSkyColored() {
        return level.dimension() == Level.OVERWORLD;
    }

    public boolean func_76568_b(int x, int z) {
        return true;
    }
}
