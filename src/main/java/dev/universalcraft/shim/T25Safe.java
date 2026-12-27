package dev.universalcraft.shim;

import net.minecraft.resources.ResourceLocation;

/**
 * tinkers25: constants that moved into client classes but that code on a server reads too. Nothing here may name a
 * client class: a shim that does cannot be loaded on a server at all.
 */
public final class T25Safe {
    private T25Safe() { }

    /** InventoryMenu.BLOCK_ATLAS. */
    public static ResourceLocation blockAtlas() {
        return ResourceLocation.withDefaultNamespace("textures/atlas/blocks.png");
    }
}
