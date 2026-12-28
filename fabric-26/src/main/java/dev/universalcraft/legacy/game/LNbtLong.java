package dev.universalcraft.legacy.game;

import net.minecraft.nbt.LongTag;

public final class LNbtLong {
    public static LongTag create(long value) {
        return LongTag.valueOf(value);
    }

    public static long func_150291_c(LongTag tag) {
        return tag.value();
    }
}
