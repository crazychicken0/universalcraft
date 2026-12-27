package dev.universalcraft.shim;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;

/**
 * {@code Gui.GUI_ICONS_LOCATION}, textures/gui/icons.png, which 1.20.2 split into HUD sprites. Mods still blit regions
 * of the old 256x256 sheet; each region that is one of the old icons is drawn as the sprite that replaced it (a part
 * of it when the mod drew only part, as the progress bars do). The cells below are the sheet's layout in 1.20.1, checked
 * pixel by pixel against the 1.21.10 sprites (see the gui2 report). A region that is not one of them is drawn from the
 * missing texture, as before, so it shows.
 */
public final class GuiIcons {
    private GuiIcons() {}

    /** A sprite and where its cell was on the old sheet. */
    public record Cell(String sprite, int u, int v, int w, int h) { }

    private static final List<Cell> CELLS = new ArrayList<>();

    private static void cell(String sprite, int u, int v, int w, int h) { CELLS.add(new Cell(sprite, u, v, w, h)); }

    private static void hearts(String prefix, String hardcorePrefix, int u, boolean blinks) {
        cell("hud/heart/" + prefix + "full", u, 0, 9, 9);
        cell("hud/heart/" + prefix + "half", u + 9, 0, 9, 9);
        cell("hud/heart/" + hardcorePrefix + "full", u, 45, 9, 9);
        cell("hud/heart/" + hardcorePrefix + "half", u + 9, 45, 9, 9);
        if (!blinks) return;
        cell("hud/heart/" + prefix + "full_blinking", u + 18, 0, 9, 9);
        cell("hud/heart/" + prefix + "half_blinking", u + 27, 0, 9, 9);
        cell("hud/heart/" + hardcorePrefix + "full_blinking", u + 18, 45, 9, 9);
        cell("hud/heart/" + hardcorePrefix + "half_blinking", u + 27, 45, 9, 9);
    }

    static {
        cell("hud/crosshair", 0, 0, 15, 15);
        // hearts: Gui.HeartType of 1.20.1 placed type t at u = 16 + 18t (+9 half, +18 blinking); hardcore one row of 45 down
        cell("hud/heart/container", 16, 0, 9, 9);
        cell("hud/heart/container_blinking", 25, 0, 9, 9);
        cell("hud/heart/container_hardcore", 16, 45, 9, 9);
        cell("hud/heart/container_hardcore_blinking", 25, 45, 9, 9);
        hearts("", "hardcore_", 52, true);
        hearts("poisoned_", "poisoned_hardcore_", 88, true);
        hearts("withered_", "withered_hardcore_", 124, true);
        hearts("absorbing_", "absorbing_hardcore_", 160, false);
        hearts("frozen_", "frozen_hardcore_", 178, false);
        // armour and mount hearts share the row at 9
        cell("hud/armor_empty", 16, 9, 9, 9);
        cell("hud/armor_half", 25, 9, 9, 9);
        cell("hud/armor_full", 34, 9, 9, 9);
        cell("hud/heart/vehicle_container", 52, 9, 9, 9);
        cell("hud/heart/vehicle_full", 88, 9, 9, 9);
        cell("hud/heart/vehicle_half", 97, 9, 9, 9);
        cell("hud/air", 16, 18, 9, 9);
        cell("hud/air_bursting", 25, 18, 9, 9);
        cell("hud/food_empty", 16, 27, 9, 9);
        cell("hud/food_full", 52, 27, 9, 9);
        cell("hud/food_half", 61, 27, 9, 9);
        cell("hud/food_full_hunger", 88, 27, 9, 9);
        cell("hud/food_half_hunger", 97, 27, 9, 9);
        cell("hud/food_empty_hunger", 133, 27, 9, 9);
        cell("hud/experience_bar_background", 0, 64, 182, 5);
        cell("hud/experience_bar_progress", 0, 69, 182, 5);
        cell("hud/jump_bar_cooldown", 0, 74, 182, 5);
        cell("hud/jump_bar_background", 0, 84, 182, 5);
        cell("hud/jump_bar_progress", 0, 89, 182, 5);
        cell("hud/hotbar_attack_indicator_background", 0, 94, 18, 18);
        cell("hud/hotbar_attack_indicator_progress", 18, 94, 18, 18);
        cell("hud/crosshair_attack_indicator_background", 36, 94, 16, 4);
        cell("hud/crosshair_attack_indicator_progress", 52, 94, 16, 4);
        cell("hud/crosshair_attack_indicator_full", 68, 94, 16, 16);
    }

    /** The old sheet's name, for Gui.GUI_ICONS_LOCATION. */
    public static ResourceLocation location() {
        return ResourceLocation.withDefaultNamespace("textures/gui/icons.png");
    }

    public static boolean isSheet(ResourceLocation tex) {
        return tex != null && "minecraft".equals(tex.getNamespace()) && "textures/gui/icons.png".equals(tex.getPath());
    }

    /** The cell wholly holding the region, or null. */
    public static Cell find(int u, int v, int w, int h) {
        if (w <= 0 || h <= 0) return null;
        for (Cell c : CELLS) {
            if (u >= c.u && v >= c.v && u + w <= c.u + c.w && v + h <= c.v + c.h) return c;
        }
        return null;
    }

    public static List<Cell> cells() { return List.copyOf(CELLS); }

    public static ResourceLocation sprite(Cell c) { return ResourceLocation.withDefaultNamespace(c.sprite()); }
}
