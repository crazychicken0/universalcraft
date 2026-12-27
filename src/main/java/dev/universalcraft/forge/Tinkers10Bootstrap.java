package dev.universalcraft.forge;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;

/**
 * tinkers10's start: Forge events whose posting points Fabric API's callbacks share (RegisterCommandsEvent,
 * ServerStoppingEvent). The combat, living and player events are posted by forge.mixin10.
 */
public final class Tinkers10Bootstrap implements ModInitializer {
    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) ->
                MinecraftForge.EVENT_BUS.post(new RegisterCommandsEvent(dispatcher, selection, context)));
        // client27
        ServerLifecycleEvents.SERVER_STARTING.register(server ->
                MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.server.ServerAboutToStartEvent(server)));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((entity, level) ->
                MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.EntityJoinLevelEvent(entity, level, false)));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> MinecraftForge.EVENT_BUS.post(new ServerStoppingEvent(server)));
    }
}