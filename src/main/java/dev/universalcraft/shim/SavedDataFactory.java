package dev.universalcraft.shim;

import java.util.function.BiFunction;
import java.util.function.Supplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

/** Stands in for SavedData.Factory, removed in 1.21.5: constructor, deserializer, type. */
public record SavedDataFactory<T extends SavedData>(Supplier<T> comp_1590, BiFunction<CompoundTag, HolderLookup.Provider, T> comp_1591, DataFixTypes comp_1592) {
    /** NeoForge's constructor without a data fixer. */
    public SavedDataFactory(Supplier<T> constructor, BiFunction<CompoundTag, HolderLookup.Provider, T> deserializer) {
        this(constructor, deserializer, null);
    }
}
