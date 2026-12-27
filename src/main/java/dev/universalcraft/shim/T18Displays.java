package dev.universalcraft.shim;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;

/**
 * tinkers18: Forge's ItemDisplayContext.create. The game's enum cannot grow, so a mod's context is its fallback, as
 * Forge draws a model that has no transform of its own for it. Only how such items are drawn differs. A context
 * with no fallback (allowed by Forge) is drawn without a transform, which is NONE.
 */
public final class T18Displays {
    private T18Displays() {
    }

    public static ItemDisplayContext create(String name, ResourceLocation id, ItemDisplayContext fallback) {
        if (fallback == null) fallback = ItemDisplayContext.NONE;
        dev.universalcraft.forge.T20DisplayContexts.made(id, fallback);
        return fallback;
    }
}
