package net.neoforged.neoforge.client.event;

import dev.universalcraft.gui.ForgeKeys;
import dev.universalcraft.shim.InputForge;
import net.minecraft.client.KeyMapping;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

/**
 * NeoForge's form of Forge's RegisterKeyMappingsEvent, posted to each converted NeoForge mod's bus before client setup
 * (NeoClientBootstrap), while Fabric API still takes key mappings. Mappings go the way the Forge event's do.
 * NeoForge's getOptions() is not offered: the game has made no options yet when this is posted.
 */
public class RegisterKeyMappingsEvent extends Event implements IModBusEvent {
    public RegisterKeyMappingsEvent() {
    }

    public void register(KeyMapping key) {
        ForgeKeys.register(key, InputForge.contextOf(key));
    }

    /**
     * Lists a category the mod made with new KeyMapping.Category(id) among the game's, as KeyMapping.Category.register
     * does (categories are records, equal by id). Listing one twice is refused by the game, as NeoForge refuses it.
     */
    public void registerCategory(KeyMapping.Category category) {
        KeyMapping.Category.register(category.id());
    }
}
