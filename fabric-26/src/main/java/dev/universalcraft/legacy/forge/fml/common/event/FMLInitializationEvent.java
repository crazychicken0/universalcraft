package dev.universalcraft.legacy.forge.fml.common.event;

import dev.universalcraft.legacy.forge.fml.relauncher.Side;

public class FMLInitializationEvent {
    public Side getSide() {
        return dev.universalcraft.legacy.Legacy.side();
    }
}
