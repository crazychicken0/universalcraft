package dev.universalcraft.api;

/** What UniversalCraft gives a mod's {@link UMod#start}. */
public interface UModContext {
    /** The mod's id, as in {@code universalcraft.mod.json}. Either side. */
    String id();

    /** A logger that names this mod. Either side. */
    ULog log();

    /**
     * Adds an item and returns its full id, {@code modid:name}. Only during {@link UMod#start}; on both sides, so
     * that client and server know the same items.
     *
     * @param name lower case letters, digits and {@code _ . - /}
     */
    String registerItem(String name, UItemSettings settings);

    /**
     * Adds a full cube block and the item that places it, and returns their id, {@code modid:name}. Broken in
     * survival it drops itself, unless the mod ships a loot table for it. Only during {@link UMod#start}; both sides.
     *
     * @param name lower case letters, digits and {@code _ . - /}
     */
    String registerBlock(String name, UBlockSettings settings);
}