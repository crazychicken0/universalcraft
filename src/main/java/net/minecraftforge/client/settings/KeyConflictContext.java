package net.minecraftforge.client.settings;

import dev.universalcraft.gui.ForgeKeys;

/** Forge's contexts: always, while a screen is open, while none is. */
public enum KeyConflictContext implements IKeyConflictContext {
    UNIVERSAL {
        @Override public boolean isActive() { return true; }

        @Override public boolean conflicts(IKeyConflictContext other) { return true; }
    },
    GUI {
        @Override public boolean isActive() { return ForgeKeys.screenOpen(); }

        @Override public boolean conflicts(IKeyConflictContext other) { return this == other; }
    },
    IN_GAME {
        @Override public boolean isActive() { return !GUI.isActive(); }

        @Override public boolean conflicts(IKeyConflictContext other) { return this == other; }
    }
}
