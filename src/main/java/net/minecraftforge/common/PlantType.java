// Parts of this file follow Minecraft Forge (LGPL-2.1-only), Copyright (c) Forge Development LLC and contributors.
// Changed for UniversalCraft; see THIRD-PARTY.md.
package net.minecraftforge.common;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Forge's kind of plant, as 1.20.1 had it: one instance per name (lower case letters and underscores), the seven below
 * known to Forge's default soil test ({@link dev.universalcraft.forge.T14Plants}). Mods make their own with get.
 */
public final class PlantType {
    private static final Pattern INVALID_CHARACTERS = Pattern.compile("[^a-z_]");
    private static final Map<String, PlantType> VALUES = new ConcurrentHashMap<>();

    public static final PlantType PLAINS = get("plains");
    public static final PlantType DESERT = get("desert");
    public static final PlantType BEACH = get("beach");
    public static final PlantType CAVE = get("cave");
    public static final PlantType WATER = get("water");
    public static final PlantType NETHER = get("nether");
    public static final PlantType CROP = get("crop");

    private final String name;

    private PlantType(String name) {
        this.name = name;
    }

    /** The type of this name, made on first use; a name with other characters is refused. */
    public static PlantType get(String name) {
        return VALUES.computeIfAbsent(name, n -> {
            if (INVALID_CHARACTERS.matcher(n).find()) throw new IllegalArgumentException("PlantType.get() called with invalid name: " + name);
            return new PlantType(n);
        });
    }

    public String getName() {
        return name;
    }
}
