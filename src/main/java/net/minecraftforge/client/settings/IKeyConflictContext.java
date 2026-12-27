package net.minecraftforge.client.settings;

/** Forge: when a key mapping is active, and which other mappings may share its key. */
public interface IKeyConflictContext {
    boolean isActive();

    boolean conflicts(IKeyConflictContext other);
}
