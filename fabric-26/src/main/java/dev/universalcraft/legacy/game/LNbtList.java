package dev.universalcraft.legacy.game;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

public final class LNbtList {
    public static int func_74745_c(ListTag list) {
        return list.size();
    }

    public static CompoundTag func_150305_b(ListTag list, int i) {
        return list.getCompoundOrEmpty(i);
    }

    public static Tag func_179238_g(ListTag list, int i) {
        return list.get(i);
    }

    public static void func_74742_a(ListTag list, Tag tag) {
        list.add(tag);
    }
}
