package net.minecraftforge.client.event;

import dev.universalcraft.gui.ForgeKeys;
import dev.universalcraft.shim.InputForge;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

/**
 * Posted to each mod's bus before client setup, while Fabric API still takes key mappings (before the game reads its
 * options). Mappings go to Fabric API's key mapping registry, with their Forge conflict context where it has them.
 * Forge's getOptions() is not offered: the game has made no options yet when this is posted.
 */
public class RegisterKeyMappingsEvent extends Event implements IModBusEvent {
    public RegisterKeyMappingsEvent() {
    }

    public void register(KeyMapping key) {
        ForgeKeys.register(key, InputForge.contextOf(key));
    }
}
