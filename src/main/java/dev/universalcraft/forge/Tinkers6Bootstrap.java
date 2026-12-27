package dev.universalcraft.forge;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TagsUpdatedEvent;

/** Forge events that tinkers6 posts from Fabric API events. */
public final class Tinkers6Bootstrap implements ModInitializer {
    @Override
    public void onInitialize() {
        if (FabricLoader.getInstance().isModLoaded("fabric-lifecycle-events-v1")) Tags.register();
    }

    /** Kept apart so nothing loads Fabric API's classes when it is absent. */
    static final class Tags {
        static void register() {
            CommonLifecycleEvents.TAGS_LOADED.register((registries, client) ->
                    MinecraftForge.EVENT_BUS.post(new TagsUpdatedEvent(registries, client, client && Local.integrated())));
        }
    }

    /** Only loaded on the client. */
    static final class Local {
        static boolean integrated() {
            return Minecraft.getInstance().isLocalServer();
        }
    }
}
