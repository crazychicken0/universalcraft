package net.minecraftforge.event;

import net.minecraft.core.RegistryAccess;
import net.minecraftforge.eventbus.api.Event;

/**
 * Forge's event for tags having been loaded or received. Forge posted it on the Forge bus on the server once the data's
 * tags were bound (ReloadableServerResources.updateRegistryTags), and on the client once a tags packet was applied
 * (ClientPacketListener.handleUpdateTags). UniversalCraft posts it from Fabric API's CommonLifecycleEvents.TAGS_LOADED,
 * which fires at those places, and on the client also when the tags first arrive as the player joins, which now
 * happens before play (see Tinkers6Bootstrap).
 */
public class TagsUpdatedEvent extends Event {
    private final RegistryAccess registryAccess;
    private final UpdateCause updateCause;
    private final boolean integratedServer;

    public TagsUpdatedEvent(RegistryAccess registryAccess, boolean fromClientPacket, boolean isIntegratedServerConnection) {
        this.registryAccess = registryAccess;
        this.updateCause = fromClientPacket ? UpdateCause.CLIENT_PACKET_RECEIVED : UpdateCause.SERVER_DATA_LOAD;
        this.integratedServer = isIntegratedServerConnection;
    }

    public RegistryAccess getRegistryAccess() {
        return registryAccess;
    }

    public UpdateCause getUpdateCause() {
        return updateCause;
    }

    /** Whether static data (such as caches over the game's registries) should be updated: not twice in one game. */
    public boolean shouldUpdateStaticData() {
        return updateCause == UpdateCause.SERVER_DATA_LOAD || !integratedServer;
    }

    public enum UpdateCause {
        SERVER_DATA_LOAD,
        CLIENT_PACKET_RECEIVED
    }
}
