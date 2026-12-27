package net.minecraftforge.registries;

import net.minecraft.resources.ResourceLocation;

/** Forge's implementation class of its registries, which mods cast to for what the interface does not have. */
public abstract class ForgeRegistry<V> implements IForgeRegistry<V> {
    /** The old id of a renamed entry, so that worlds and data written with it still find the entry. */
    public abstract void addAlias(ResourceLocation from, ResourceLocation to);
}