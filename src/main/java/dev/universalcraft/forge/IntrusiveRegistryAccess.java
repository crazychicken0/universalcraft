package dev.universalcraft.forge;

/** Target registry hook for discarding an entry that Forge allowed to be constructed but the game rejects. */
public interface IntrusiveRegistryAccess {
    void universalcraft$discardIntrusiveHolder(Object value);
}
