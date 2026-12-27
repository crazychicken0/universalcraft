package dev.universalcraft.shim;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import org.slf4j.LoggerFactory;

/**
 * tinkers40 (26.4): a mod that draws armour trims itself looked a sprite up in the game's trim atlas by the material's
 * name. 26.4 colours trim textures with palettes at draw time and has no such atlas, so the lookup finds nothing. A mod that
 * then tints the pattern's own texture finds it by its old path (T40ResourcesMixin).
 */
public final class T40Trim {
    private static boolean told;

    private T40Trim() { }

    public static String assetName(TrimMaterial material) {
        Identifier palette = material.paletteId();
        return palette.getPath().substring(palette.getPath().lastIndexOf('/') + 1);
    }

    /** Sheets.ARMOR_TRIMS_SHEET: an atlas without the old trim sprites. */
    public static Identifier atlas() {
        if (!told) {
            told = true;
            LoggerFactory.getLogger("UniversalCraft").warn("A mod draws armour trims from the old trim atlas, which 26.4 does not have: the material's own colours are not used");
        }
        return Identifier.withDefaultNamespace("textures/atlas/items.png");
    }
}
