package net.minecraftforge.event;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

/**
 * Forge's event for each loot table loaded from the game's or a mod's data (not from a world's data packs, which Forge
 * left out), posted while the server's data loads (ForgeLoot, from Fabric API's loot table replacement event). The
 * table may be changed in place or replaced; cancelling leaves the table empty.
 */
@Cancelable
public class LootTableLoadEvent extends Event {
    private final ResourceLocation name;
    private LootTable table;

    public LootTableLoadEvent(ResourceLocation name, LootTable table) {
        this.name = name;
        this.table = table;
    }

    public ResourceLocation getName() {
        return this.name;
    }

    public LootTable getTable() {
        return this.table;
    }

    public void setTable(LootTable table) {
        this.table = table;
    }
}
