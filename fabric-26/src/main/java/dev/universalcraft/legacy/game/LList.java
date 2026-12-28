package dev.universalcraft.legacy.game;

import net.minecraft.core.NonNullList;

public final class LList {
    public static NonNullList<?> func_191196_a() {
        return NonNullList.create();
    }

    @SuppressWarnings("unchecked")
    public static NonNullList<?> func_191197_a(int size, Object fill) {
        return NonNullList.withSize(size, fill);
    }
}
