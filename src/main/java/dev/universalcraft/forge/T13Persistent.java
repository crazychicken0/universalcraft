package dev.universalcraft.forge;

import net.minecraft.nbt.CompoundTag;

/** tinkers13: Forge's getPersistentData, which mixin13 gives every entity and block entity. */
public interface T13Persistent {
    CompoundTag getPersistentData();

    /** The persistent data of an entity or block entity. */
    static CompoundTag of(Object entityOrBlockEntity) {
        return ((T13Persistent) entityOrBlockEntity).getPersistentData();
    }
}
