package dev.universalcraft.legacy.game;

import net.minecraft.nbt.StringTag;

public final class LNbtString {
    public static StringTag create(String value) {
        return StringTag.valueOf(value);
    }

    public static String func_150285_a_(StringTag tag) {
        return tag.value();
    }
}
