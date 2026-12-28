package dev.universalcraft.legacy.game;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.Tag;

public final class LNbt {
    public static byte func_74771_c(CompoundTag t, String k) {
        return t.getByteOr(k, (byte) 0);
    }

    public static short func_74765_d(CompoundTag t, String k) {
        return t.getShortOr(k, (short) 0);
    }

    public static int func_74762_e(CompoundTag t, String k) {
        return t.getIntOr(k, 0);
    }

    public static long func_74763_f(CompoundTag t, String k) {
        return t.getLongOr(k, 0);
    }

    public static float func_74760_g(CompoundTag t, String k) {
        return t.getFloatOr(k, 0);
    }

    public static double func_74769_h(CompoundTag t, String k) {
        return t.getDoubleOr(k, 0);
    }

    public static String func_74779_i(CompoundTag t, String k) {
        return t.getStringOr(k, "");
    }

    public static boolean func_74767_n(CompoundTag t, String k) {
        return t.getBooleanOr(k, false);
    }

    public static int[] func_74759_k(CompoundTag t, String k) {
        return t.getIntArray(k).orElse(new int[0]);
    }

    public static CompoundTag func_74775_l(CompoundTag t, String k) {
        return t.getCompoundOrEmpty(k);
    }

    public static Tag func_74781_a(CompoundTag t, String k) {
        return t.get(k);
    }

    public static void func_82580_o(CompoundTag t, String k) {
        t.remove(k);
    }

    public static boolean func_74764_b(CompoundTag t, String k) {
        return t.contains(k);
    }

    /** 99 stands for any number. */
    public static boolean func_150297_b(CompoundTag t, String k, int type) {
        Tag found = t.get(k);
        return found != null && (found.getId() == type || type == 99 && found instanceof NumericTag);
    }

    public static ListTag func_150295_c(CompoundTag t, String k, int type) {
        return t.getListOrEmpty(k);
    }

    public static void func_74774_a(CompoundTag t, String k, byte v) {
        t.putByte(k, v);
    }

    public static void func_74777_a(CompoundTag t, String k, short v) {
        t.putShort(k, v);
    }

    public static void func_74768_a(CompoundTag t, String k, int v) {
        t.putInt(k, v);
    }

    public static void func_74772_a(CompoundTag t, String k, long v) {
        t.putLong(k, v);
    }

    public static void func_74776_a(CompoundTag t, String k, float v) {
        t.putFloat(k, v);
    }

    public static void func_74780_a(CompoundTag t, String k, double v) {
        t.putDouble(k, v);
    }

    public static void func_74778_a(CompoundTag t, String k, String v) {
        t.putString(k, v);
    }

    public static void func_74757_a(CompoundTag t, String k, boolean v) {
        t.putBoolean(k, v);
    }

    public static void func_74783_a(CompoundTag t, String k, int[] v) {
        t.putIntArray(k, v);
    }

    public static void func_74782_a(CompoundTag t, String k, Tag v) {
        t.put(k, v);
    }

    public static CompoundTag func_74737_b(CompoundTag t) {
        return t.copy();
    }
}
