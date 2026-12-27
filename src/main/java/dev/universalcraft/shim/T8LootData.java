package dev.universalcraft.shim;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.loot.LootDataType;

import java.util.Collection;

/**
 * Stands in for 1.20.1's LootDataManager (MinecraftServer.getLootData()): loot tables, predicates and item modifiers
 * are the server's reloadable registries now. getKeys is declared under both its intermediary name (1.21.10) and its
 * Mojang name (26.4), the names converted mods call it by.
 */
public final class T8LootData {
    private final MinecraftServer server;

    T8LootData(MinecraftServer server) {
        this.server = server;
    }

    /** getKeys(type): the ids of all entries of that kind. */
    public Collection<ResourceLocation> method_51193(LootDataType<?> type) {
        return server.reloadableRegistries().lookup().lookupOrThrow(type.registryKey()).listElementIds().map(k -> k.location()).toList();
    }

    public Collection<ResourceLocation> getKeys(LootDataType<?> type) {
        return method_51193(type);
    }
}
