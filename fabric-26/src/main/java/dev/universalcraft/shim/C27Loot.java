package dev.universalcraft.shim;

import net.minecraft.world.level.storage.loot.LootContext;

/** LootContext.getResolver() of 1.20.1. */
public final class C27Loot {
    private C27Loot() {
    }

    public static C27LootResolver resolver(LootContext context) {
        return C27LootResolver.of(context);
    }
}