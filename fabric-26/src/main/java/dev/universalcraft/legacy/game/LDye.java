package dev.universalcraft.legacy.game;

import net.minecraft.world.item.DyeColor;

public final class LDye {
    public static DyeColor SILVER() {
        return DyeColor.LIGHT_GRAY;
    }

    public static int func_176765_a(DyeColor c) {
        return c.getId();
    }

    public static int func_176767_b(DyeColor c) {
        return 15 - c.getId();
    }

    public static int func_176767_c(DyeColor c) {
        return 15 - c.getId();
    }

    public static DyeColor func_176764_b(int meta) {
        return DyeColor.byId(meta);
    }

    public static DyeColor func_176766_a(int damage) {
        return DyeColor.byId(15 - damage);
    }

    public static String func_176610_l(DyeColor c) {
        return c.getSerializedName();
    }
}
