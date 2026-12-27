package dev.universalcraft.forge;

import net.fabricmc.api.ModInitializer;

/** tinkers8's start: Forge's loot modifiers, loot table events and the forge:loot_table_id condition (ForgeLoot). */
public final class Tinkers8Bootstrap implements ModInitializer {
    @Override
    public void onInitialize() {
        ForgeLoot.init();
        ForgeLootCondition.register();
        T21ToolActionCondition.register(); // tinkers21
    }
}