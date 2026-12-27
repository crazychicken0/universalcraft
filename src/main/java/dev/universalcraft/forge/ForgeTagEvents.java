package dev.universalcraft.forge;

import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;

/** Tag reloads, from Fabric API's lifecycle events; kept apart so that nothing else needs that module. */
final class ForgeTagEvents {
    private ForgeTagEvents() { }

    static void onTagsLoaded(Runnable action) {
        CommonLifecycleEvents.TAGS_LOADED.register((registries, client) -> action.run());
    }
}
