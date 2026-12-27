package dev.universalcraft.api;

/** The start class of a mod written for UniversalCraft: the class that {@code main} in {@code universalcraft.mod.json} names. */
public interface UMod {
    /**
     * Called once while the game loads, on a client and on a dedicated server alike. Register blocks, items and
     * listeners here. An exception thrown here stops the game, with the mod's name in the log.
     */
    void start(UModContext mod);
}