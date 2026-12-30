package dev.universalcraft.shim;

import com.google.common.collect.ImmutableList;

/** Signature fixture for rules that replace Villager.MEMORY_TYPES on 26.4. */
public final class NeoVillagerMemoryTestShim {
    private static ImmutableList<?> memories = ImmutableList.of();

    private NeoVillagerMemoryTestShim() { }

    public static ImmutableList<?> memoryTypes() {
        return memories;
    }

    public static void setMemoryTypes(ImmutableList<?> types) {
        memories = types;
    }
}
