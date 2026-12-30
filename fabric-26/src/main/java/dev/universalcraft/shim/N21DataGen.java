package dev.universalcraft.shim;

/** Runtime-only answer for NeoForge 1.21.1's datagen-mode guard. */
public final class N21DataGen {
    private N21DataGen() { }

    public static boolean isRunning() {
        return false;
    }
}
